/* CineBook - Theatre Ticket Booking frontend
 * Vanilla JS + fetch() talking to the Spring Boot REST API (/api/v1/theatre-bookings).
 */
(function () {
    'use strict';

    const API = '/api/v1/theatre-bookings';
    const $ = (sel, root = document) => root.querySelector(sel);
    const $$ = (sel, root = document) => Array.from(root.querySelectorAll(sel));
    const money = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' });
    const SUGGESTED_MOVIES = ['Inception', 'Interstellar', 'Oppenheimer', 'Dune: Part Two', 'The Dark Knight'];

    const state = {
        hall: { rowLabels: 'ABCDEFGH'.split(''), seatsPerRow: 10, aisleAfter: 5, maxSeatsPerBooking: 10, defaultUnitPrice: 200 },
        selected: new Set(),
        booked: new Set(),
        bookings: [],
        editingId: null,
        pendingDeleteId: null,
        availabilityToken: 0
    };

    let els = {};
    let deleteModal = null;
    let availabilityTimer = null;

    /* ───────────────────────── helpers ───────────────────────── */

    const pad = n => String(n).padStart(2, '0');
    const todayStr = () => {
        const d = new Date();
        return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
    };
    const esc = v => String(v == null ? '' : v).replace(/[&<>"']/g, c =>
        ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

    function formatDate(iso) {
        const [y, m, d] = String(iso).split('-').map(Number);
        return new Date(y, m - 1, d).toLocaleDateString('en-GB', { day: '2-digit', month: 'short', year: 'numeric' });
    }

    function parseShowTime(text) {
        const m = /^(\d{1,2}):(\d{2})\s?(AM|PM)$/i.exec(text || '');
        if (!m) return null;
        let h = parseInt(m[1], 10) % 12;
        if (m[3].toUpperCase() === 'PM') h += 12;
        return h * 60 + parseInt(m[2], 10);
    }

    class ApiError extends Error {
        constructor(message, status, fieldErrors) {
            super(message);
            this.status = status;
            this.fieldErrors = fieldErrors || {};
        }
    }

    /** fetch wrapper: handles 204 No Content, JSON error bodies and network failures. */
    async function request(path, options = {}) {
        const init = Object.assign({}, options, {
            headers: Object.assign({ 'Accept': 'application/json' },
                options.body ? { 'Content-Type': 'application/json' } : {})
        });
        let res;
        try {
            res = await fetch(path, init);
        } catch (e) {
            throw new ApiError('Cannot reach the server. Is the Spring Boot application running?', 0);
        }
        if (res.status === 204) return null;
        const text = await res.text();
        let data = null;
        if (text) {
            try { data = JSON.parse(text); } catch (e) { data = null; }
        }
        if (!res.ok) {
            throw new ApiError((data && data.message) || ('Request failed (' + res.status + ')'),
                res.status, data && data.fieldErrors);
        }
        return data;
    }

    function toast(message, type = 'success') {
        const el = document.createElement('div');
        el.className = 'toast align-items-center text-bg-' + type + ' border-0';
        el.setAttribute('role', 'alert');
        el.setAttribute('aria-live', 'assertive');
        el.setAttribute('aria-atomic', 'true');
        el.innerHTML = '<div class="d-flex"><div class="toast-body"></div>' +
            '<button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast" aria-label="Close"></button></div>';
        $('.toast-body', el).textContent = message;
        $('#toastArea').appendChild(el);
        el.addEventListener('hidden.bs.toast', () => el.remove());
        new bootstrap.Toast(el, { delay: 4500 }).show();
    }

    /* ───────────────────────── validation UI ───────────────────────── */

    function setInvalid(el, msg) {
        el.classList.add('is-invalid');
        el.classList.remove('is-valid');
        const fb = el.parentElement.querySelector('.invalid-feedback');
        if (fb && msg) fb.textContent = msg;
    }
    function setValid(el) {
        el.classList.remove('is-invalid');
        el.classList.add('is-valid');
    }
    function clearValidation(root) {
        $$('.is-invalid, .is-valid', root).forEach(e => e.classList.remove('is-invalid', 'is-valid'));
    }
    function showFormAlert(message, list) {
        els.formAlert.innerHTML = '';
        const strong = document.createElement('div');
        strong.textContent = message;
        els.formAlert.appendChild(strong);
        if (list && list.length) {
            const ul = document.createElement('ul');
            ul.className = 'mb-0 mt-1 ps-3';
            list.forEach(t => { const li = document.createElement('li'); li.textContent = t; ul.appendChild(li); });
            els.formAlert.appendChild(ul);
        }
        els.formAlert.classList.remove('d-none');
    }
    function hideFormAlert() { els.formAlert.classList.add('d-none'); }

    /** Client-side validation mirrors the server rules. Returns true when the form is OK. */
    function validateForm() {
        let ok = true;
        const check = (el, valid, msg) => { if (valid) setValid(el); else { setInvalid(el, msg); ok = false; } };

        const name = els.customer.value.trim();
        check(els.customer, name.length >= 2 && name.length <= 100 && /^[\p{L}][\p{L} .'-]*$/u.test(name),
            'Enter a valid name (2-100 letters; spaces . \' - allowed)');

        const movie = els.movie.value.trim();
        check(els.movie, movie.length > 0 && movie.length <= 100, 'Movie name is required (max 100 characters)');

        const date = els.date.value;
        let dateMsg = '';
        if (!date) dateMsg = 'Show date is required';
        else if (date < todayStr()) dateMsg = 'Show date cannot be in the past';
        check(els.date, dateMsg === '', dateMsg);

        const time = els.time.value;
        let timeMsg = '';
        if (!time) timeMsg = 'Select a show time';
        else if (date === todayStr()) {
            const now = new Date();
            if (parseShowTime(time) < now.getHours() * 60 + now.getMinutes()) timeMsg = 'This show has already started today';
        }
        check(els.time, timeMsg === '', timeMsg);

        const priceText = els.price.value.trim();
        const price = parseFloat(priceText);
        check(els.price, /^\d+(\.\d{1,2})?$/.test(priceText) && price > 0 && price <= 99999999.99,
            'Enter a price greater than 0 (max 2 decimals)');

        const n = state.selected.size;
        if (n < 1) {
            els.seatsFeedback.textContent = 'Select at least one seat on the hall map.';
            els.seatsFeedback.classList.remove('d-none');
            ok = false;
        } else if (n > state.hall.maxSeatsPerBooking) {
            els.seatsFeedback.textContent = 'You can book at most ' + state.hall.maxSeatsPerBooking + ' seats at once.';
            els.seatsFeedback.classList.remove('d-none');
            ok = false;
        } else {
            els.seatsFeedback.classList.add('d-none');
        }
        return ok;
    }

    /* ───────────────────────── seat map ───────────────────────── */

    function buildSeatMap() {
        const grid = els.seatGrid;
        grid.innerHTML = '';
        const { rowLabels, seatsPerRow, aisleAfter } = state.hall;
        const label = text => {
            const s = document.createElement('span');
            s.className = 'row-label';
            s.textContent = text;
            s.setAttribute('aria-hidden', 'true');
            return s;
        };
        rowLabels.forEach(rowName => {
            const row = document.createElement('div');
            row.className = 'seat-row';
            row.appendChild(label(rowName));
            for (let n = 1; n <= seatsPerRow; n++) {
                const id = rowName + n;
                const btn = document.createElement('button');
                btn.type = 'button';
                btn.className = 'seat';
                btn.dataset.seat = id;
                btn.textContent = n;
                btn.title = 'Seat ' + id;
                btn.setAttribute('aria-label', 'Seat ' + id);
                btn.setAttribute('aria-pressed', 'false');
                row.appendChild(btn);
                if (aisleAfter > 0 && n === aisleAfter && n < seatsPerRow) {
                    const gap = document.createElement('span');
                    gap.className = 'aisle';
                    row.appendChild(gap);
                }
            }
            row.appendChild(label(rowName));
            grid.appendChild(row);
        });
        paintSeats();
    }

    function paintSeats() {
        $$('.seat', els.seatGrid).forEach(btn => {
            const id = btn.dataset.seat;
            const isBooked = state.booked.has(id);
            const isSelected = state.selected.has(id);
            btn.classList.toggle('booked', isBooked);
            btn.classList.toggle('selected', isSelected && !isBooked);
            btn.disabled = isBooked;
            btn.setAttribute('aria-pressed', isSelected && !isBooked ? 'true' : 'false');
            btn.title = 'Seat ' + id + (isBooked ? ' - already booked' : '');
        });
        els.hallSelectedCount.textContent = state.selected.size;
    }

    function currentShow() {
        const movieName = els.movie.value.trim();
        const showDate = els.date.value;
        const showTime = els.time.value;
        return movieName && showDate && showTime ? { movieName, showDate, showTime } : null;
    }

    function setHint(text) { els.hallHint.textContent = text; }

    async function refreshAvailability() {
        const show = currentShow();
        const token = ++state.availabilityToken;
        if (!show) {
            state.booked = new Set();
            setHint('Choose a movie, date and show time to load live seat availability.');
            paintSeats();
            updateSummary();
            return;
        }
        try {
            const q = new URLSearchParams(show);
            if (state.editingId) q.set('excludeId', state.editingId);
            const seats = await request(API + '/seats/booked?' + q.toString());
            if (token !== state.availabilityToken) return; // a newer request superseded this one
            state.booked = new Set(seats);
            let dropped = 0;
            state.selected.forEach(s => { if (state.booked.has(s)) { state.selected.delete(s); dropped++; } });
            const total = state.hall.rowLabels.length * state.hall.seatsPerRow;
            setHint(seats.length + ' of ' + total + ' seats already booked for this show.' +
                (dropped ? ' ' + dropped + ' of your selected seat(s) were just taken.' : ''));
        } catch (err) {
            if (token !== state.availabilityToken) return;
            state.booked = new Set();
            setHint(err.message);
        }
        paintSeats();
        updateSummary();
    }

    function scheduleAvailability() {
        clearTimeout(availabilityTimer);
        availabilityTimer = setTimeout(refreshAvailability, 350);
    }

    function toggleSeat(id) {
        if (state.booked.has(id)) return;
        if (!currentShow()) {
            toast('Pick the movie, date and show time first.', 'warning');
            [els.movie, els.date, els.time].forEach(e => { if (!e.value.trim()) setInvalid(e, 'Required'); });
            return;
        }
        if (state.selected.has(id)) {
            state.selected.delete(id);
        } else {
            if (state.selected.size >= state.hall.maxSeatsPerBooking) {
                toast('You can book at most ' + state.hall.maxSeatsPerBooking + ' seats at once.', 'warning');
                return;
            }
            state.selected.add(id);
        }
        els.seatsFeedback.classList.add('d-none');
        paintSeats();
        updateSummary();
    }

    function sortedSeats() {
        return Array.from(state.selected).sort((a, b) =>
            a.charCodeAt(0) - b.charCodeAt(0) || parseInt(a.slice(1), 10) - parseInt(b.slice(1), 10));
    }

    function updateSummary() {
        const seats = sortedSeats();
        const price = parseFloat(els.price.value);
        const validPrice = isFinite(price) && price > 0;
        els.sumSeats.innerHTML = seats.length
            ? seats.map(s => '<span class="seat-chip">' + esc(s) + '</span>').join('')
            : '<span class="text-muted small">None yet</span>';
        els.sumCount.textContent = seats.length;
        els.sumPrice.textContent = validPrice ? money.format(price) : '₹0.00';
        els.sumTotal.textContent = validPrice ? money.format(price * seats.length) : '₹0.00';
        els.hallSelectedCount.textContent = seats.length;
    }

    /* The one special effect: mouse-driven 3D tilt of the hall + macOS-dock style seat magnification. */
    function enableHallMotion() {
        const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
        const fine = window.matchMedia('(hover: hover) and (pointer: fine)').matches;
        if (reduce || !fine) return;

        const scene = els.hallScene;
        const stage = els.hallStage;
        let frame = null;
        let pointer = null;

        const apply = () => {
            frame = null;
            if (!pointer) return;
            const r = scene.getBoundingClientRect();
            const px = (pointer.x - r.left) / r.width - 0.5;
            const py = (pointer.y - r.top) / r.height - 0.5;
            stage.style.setProperty('--rx', (22 - py * 10).toFixed(2) + 'deg');
            stage.style.setProperty('--ry', (px * 16).toFixed(2) + 'deg');
            $$('.seat', els.seatGrid).forEach(seat => {
                if (seat.disabled) { seat.style.setProperty('--s', '1'); return; }
                const b = seat.getBoundingClientRect();
                const d = Math.hypot(pointer.x - (b.left + b.width / 2), pointer.y - (b.top + b.height / 2));
                const s = 1 + 0.55 * Math.max(0, 1 - d / 105);
                seat.style.setProperty('--s', s.toFixed(3));
            });
        };

        scene.addEventListener('pointermove', e => {
            if (e.pointerType !== 'mouse') return;
            pointer = { x: e.clientX, y: e.clientY };
            if (!frame) frame = requestAnimationFrame(apply);
        });
        scene.addEventListener('pointerleave', () => {
            pointer = null;
            if (frame) { cancelAnimationFrame(frame); frame = null; }
            stage.style.removeProperty('--rx');
            stage.style.removeProperty('--ry');
            $$('.seat', els.seatGrid).forEach(seat => seat.style.removeProperty('--s'));
        });
    }

    /* ───────────────────────── rendering ───────────────────────── */

    function statusBadge(dateStr) {
        const t = todayStr();
        if (dateStr < t) return '<span class="badge text-bg-secondary">Completed</span>';
        if (dateStr === t) return '<span class="badge text-bg-success">Today</span>';
        return '<span class="badge text-bg-primary">Upcoming</span>';
    }

    function seatChips(list) {
        return list && list.length
            ? list.map(s => '<span class="seat-chip">' + esc(s) + '</span>').join('')
            : '<span class="text-muted small">-</span>';
    }

    function rowHtml(b, withActions) {
        let html = '<tr>' +
            '<td class="fw-semibold">#' + esc(b.bookingId) + '</td>' +
            '<td>' + esc(b.customerName) + '</td>' +
            '<td>' + esc(b.movieName) + '</td>' +
            '<td class="text-nowrap">' + esc(formatDate(b.showDate)) + '</td>' +
            '<td class="text-nowrap">' + esc(b.showTime) + '</td>' +
            '<td>' + seatChips(b.seatNumbers) + '</td>' +
            '<td class="text-end">' + esc(b.seatsBooked) + '</td>' +
            '<td class="text-end fw-semibold">' + esc(money.format(b.totalAmount)) + '</td>' +
            '<td>' + statusBadge(b.showDate) + '</td>';
        if (withActions) {
            html += '<td class="text-end text-nowrap">' +
                '<button class="btn btn-sm btn-outline-primary me-1" data-action="edit" data-id="' + esc(b.bookingId) + '" title="Edit"><i class="bi bi-pencil-square"></i></button>' +
                '<button class="btn btn-sm btn-outline-danger" data-action="delete" data-id="' + esc(b.bookingId) + '" title="Cancel booking"><i class="bi bi-trash3"></i></button>' +
                '</td>';
        }
        return html + '</tr>';
    }

    function renderBookings() {
        els.bookingCount.textContent = state.bookings.length;
        els.bookingsBody.innerHTML = state.bookings.length
            ? state.bookings.map(b => rowHtml(b, true)).join('')
            : '<tr class="empty-row"><td colspan="10"><i class="bi bi-ticket-perforated fs-3 d-block mb-1"></i>No bookings yet - book your first seats above.</td></tr>';
    }

    /* ───────────────────────── data loading ───────────────────────── */

    async function loadBookings() {
        try {
            state.bookings = await request(API);
            renderBookings();
        } catch (err) {
            toast(err.message, 'danger');
        }
    }

    async function loadSummary() {
        try {
            const s = await request(API + '/reports/summary');
            els.statBookings.textContent = s.totalBookings;
            els.statSeats.textContent = s.totalSeats;
            els.statRevenue.textContent = money.format(s.totalRevenue);
        } catch (err) { /* the bookings table already reports connection problems */ }
    }

    async function loadMovies() {
        let names = [];
        try { names = await request(API + '/movies'); } catch (err) { /* fall back to suggestions */ }
        const all = Array.from(new Set(names.concat(SUGGESTED_MOVIES)));
        $('#movieList').innerHTML = all.map(n => '<option value="' + esc(n) + '"></option>').join('');
    }

    async function loadHall() {
        try {
            const h = await request(API + '/hall');
            state.hall = Object.assign(state.hall, h);
        } catch (err) { /* keep defaults */ }
        els.hallMax.textContent = state.hall.maxSeatsPerBooking;
        if (!state.editingId) els.price.value = state.hall.defaultUnitPrice;
    }

    /* ───────────────────────── booking form ───────────────────────── */

    function setBusy(busy) {
        els.submitBtn.disabled = busy;
        els.submitSpinner.classList.toggle('d-none', !busy);
        els.submitIcon.classList.toggle('d-none', busy);
    }

    function setFormMode(editing) {
        els.formTitle.textContent = editing ? 'Edit Booking' : 'New Booking';
        els.submitLabel.textContent = editing ? 'Update Booking' : 'Confirm Booking';
        els.editBanner.classList.toggle('d-none', !editing);
        els.editBanner.classList.toggle('d-flex', !!editing);
    }

    function resetForm() {
        els.form.reset();
        clearValidation(els.form);
        hideFormAlert();
        els.seatsFeedback.classList.add('d-none');
        state.selected.clear();
        state.editingId = null;
        els.price.value = state.hall.defaultUnitPrice;
        setFormMode(false);
        refreshAvailability();
    }

    function ensureTimeOption(value) {
        if (!value) return;
        const exists = $$('option', els.time).some(o => o.value === value || o.textContent === value);
        if (!exists) {
            const opt = document.createElement('option');
            opt.textContent = value;
            els.time.appendChild(opt);
        }
    }

    function startEdit(id) {
        const b = state.bookings.find(x => x.bookingId === id);
        if (!b) return;
        clearValidation(els.form);
        hideFormAlert();
        state.editingId = id;
        els.customer.value = b.customerName;
        els.movie.value = b.movieName;
        els.date.value = b.showDate;
        ensureTimeOption(b.showTime);
        els.time.value = b.showTime;
        els.price.value = b.unitPrice != null ? b.unitPrice : state.hall.defaultUnitPrice;
        state.selected = new Set(b.seatNumbers || []);
        els.editId.textContent = id;
        setFormMode(true);
        updateSummary();
        refreshAvailability();
        $('#booking').scrollIntoView({ behavior: 'smooth' });
        if (!b.seatNumbers || !b.seatNumbers.length) {
            toast('This booking has no seat numbers yet - pick ' + b.seatsBooked + ' seat(s) on the map.', 'info');
        }
        els.customer.focus({ preventScroll: true });
    }

    async function onSubmit(e) {
        e.preventDefault();
        hideFormAlert();
        if (!validateForm()) return;

        const seats = sortedSeats();
        const payload = {
            customerName: els.customer.value.trim(),
            movieName: els.movie.value.trim(),
            showDate: els.date.value,
            showTime: els.time.value,
            seatsBooked: seats.length,
            seatNumbers: seats,
            unitPrice: parseFloat(els.price.value)
        };
        const editing = state.editingId;
        setBusy(true);
        try {
            const saved = await request(editing ? API + '/' + editing : API,
                { method: editing ? 'PUT' : 'POST', body: JSON.stringify(payload) });
            toast(editing
                ? 'Booking #' + saved.bookingId + ' updated.'
                : 'Booking #' + saved.bookingId + ' confirmed - ' + money.format(saved.totalAmount) + '.');
            resetForm();
            await Promise.all([loadBookings(), loadSummary(), loadMovies()]);
        } catch (err) {
            const details = [];
            Object.keys(err.fieldErrors || {}).forEach(field => {
                const input = fieldInput(field);
                if (input) setInvalid(input, err.fieldErrors[field]);
                else details.push(field + ': ' + err.fieldErrors[field]);
            });
            showFormAlert(err.message, details);
            if (err.status === 409) refreshAvailability();
        } finally {
            setBusy(false);
        }
    }

    function fieldInput(field) {
        return { customerName: els.customer, movieName: els.movie, showDate: els.date, showTime: els.time, unitPrice: els.price }[field];
    }

    /* ───────────────────────── delete ───────────────────────── */

    function askDelete(id) {
        const b = state.bookings.find(x => x.bookingId === id);
        if (!b) return;
        state.pendingDeleteId = id;
        els.deleteDetails.textContent = '#' + b.bookingId + ' · ' + b.customerName + ' · ' + b.movieName +
            ' · ' + formatDate(b.showDate) + ' ' + b.showTime;
        deleteModal.show();
    }

    async function confirmDelete() {
        const id = state.pendingDeleteId;
        if (!id) return;
        els.deleteSpinner.classList.remove('d-none');
        els.confirmDeleteBtn.disabled = true;
        try {
            await request(API + '/' + id, { method: 'DELETE' });
            deleteModal.hide();
            toast('Booking #' + id + ' cancelled.');
            if (state.editingId === id) resetForm();
            await Promise.all([loadBookings(), loadSummary()]);
            refreshAvailability();
        } catch (err) {
            deleteModal.hide();
            toast(err.message, 'danger');
            await loadBookings();
        } finally {
            els.deleteSpinner.classList.add('d-none');
            els.confirmDeleteBtn.disabled = false;
            state.pendingDeleteId = null;
        }
    }

    /* ───────────────────────── reports ───────────────────────── */

    async function runReport(path, params, title) {
        try {
            const q = new URLSearchParams(params);
            const list = await request(API + '/reports/' + path + '?' + q.toString());
            renderReport(title, list);
        } catch (err) {
            toast(err.message, 'danger');
        }
    }

    function renderReport(title, list) {
        const seats = list.reduce((sum, b) => sum + b.seatsBooked, 0);
        const revenue = list.reduce((sum, b) => sum + Number(b.totalAmount), 0);
        els.reportTitle.textContent = title;
        els.reportBadges.innerHTML =
            '<span class="badge text-bg-dark">' + list.length + ' booking(s)</span>' +
            '<span class="badge text-bg-primary">' + seats + ' seat(s)</span>' +
            '<span class="badge text-bg-success">' + esc(money.format(revenue)) + '</span>';
        els.reportBody.innerHTML = list.length
            ? list.map(b => rowHtml(b, false)).join('')
            : '<tr class="empty-row"><td colspan="9"><i class="bi bi-search fs-3 d-block mb-1"></i>No bookings match this report.</td></tr>';
        els.reportResult.classList.remove('d-none');
        els.reportResult.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    }

    function bindReportForm(form, input, run) {
        form.addEventListener('submit', e => {
            e.preventDefault();
            const value = input.value.trim();
            if (!value) { setInvalid(input); return; }
            input.classList.remove('is-invalid');
            run(value);
        });
        input.addEventListener('input', () => input.classList.remove('is-invalid'));
    }

    /* ───────────────────────── init ───────────────────────── */

    function cacheElements() {
        els = {
            form: $('#bookingForm'), customer: $('#customerName'), movie: $('#movieName'), date: $('#showDate'),
            time: $('#showTime'), price: $('#unitPrice'), submitBtn: $('#submitBtn'), submitLabel: $('#submitLabel'),
            submitSpinner: $('#submitSpinner'), submitIcon: $('#submitIcon'), resetBtn: $('#resetBtn'),
            formAlert: $('#formAlert'), formTitle: $('#formTitle'), editBanner: $('#editBanner'), editId: $('#editId'),
            cancelEditBtn: $('#cancelEditBtn'), seatsFeedback: $('#seatsFeedback'),
            sumSeats: $('#sumSeats'), sumCount: $('#sumCount'), sumPrice: $('#sumPrice'), sumTotal: $('#sumTotal'),
            hallScene: $('#hallScene'), hallStage: $('#hallStage'), seatGrid: $('#seatGrid'), hallHint: $('#hallHint'),
            hallSelectedCount: $('#hallSelectedCount'), hallMax: $('#hallMax'), clearSeatsBtn: $('#clearSeatsBtn'),
            bookingsBody: $('#bookingsBody'), bookingCount: $('#bookingCount'), refreshBtn: $('#refreshBtn'),
            statBookings: $('#statBookings'), statSeats: $('#statSeats'), statRevenue: $('#statRevenue'),
            reportResult: $('#reportResult'), reportTitle: $('#reportTitle'), reportBadges: $('#reportBadges'),
            reportBody: $('#reportBody'), clearReportBtn: $('#clearReportBtn'),
            deleteDetails: $('#deleteDetails'), confirmDeleteBtn: $('#confirmDeleteBtn'), deleteSpinner: $('#deleteSpinner')
        };
        deleteModal = new bootstrap.Modal($('#deleteModal'));
    }

    function bindEvents() {
        els.form.addEventListener('submit', onSubmit);
        els.resetBtn.addEventListener('click', resetForm);
        els.cancelEditBtn.addEventListener('click', resetForm);
        els.refreshBtn.addEventListener('click', () => { loadBookings(); loadSummary(); });
        els.clearSeatsBtn.addEventListener('click', () => { state.selected.clear(); paintSeats(); updateSummary(); });

        els.seatGrid.addEventListener('click', e => {
            const btn = e.target.closest('.seat');
            if (btn) toggleSeat(btn.dataset.seat);
        });

        els.bookingsBody.addEventListener('click', e => {
            const btn = e.target.closest('button[data-action]');
            if (!btn) return;
            const id = parseInt(btn.dataset.id, 10);
            if (btn.dataset.action === 'edit') startEdit(id);
            else askDelete(id);
        });
        els.confirmDeleteBtn.addEventListener('click', confirmDelete);

        // Live availability + summary
        [els.movie, els.date, els.time].forEach(el => {
            el.addEventListener('input', () => { el.classList.remove('is-invalid'); scheduleAvailability(); });
            el.addEventListener('change', scheduleAvailability);
        });
        els.customer.addEventListener('input', () => els.customer.classList.remove('is-invalid'));
        els.price.addEventListener('input', () => { els.price.classList.remove('is-invalid'); updateSummary(); });

        // Reports
        bindReportForm($('#repDateForm'), $('#repDate'),
            v => runReport('date', { showDate: v }, 'Bookings for show date ' + formatDate(v)));
        bindReportForm($('#repMovieForm'), $('#repMovie'),
            v => runReport('movie', { movieName: v }, 'Bookings for movie "' + v + '"'));
        bindReportForm($('#repCustomerForm'), $('#repCustomer'),
            v => runReport('customer', { customerName: v }, 'Bookings by customer "' + v + '"'));
        els.clearReportBtn.addEventListener('click', () => els.reportResult.classList.add('d-none'));
    }

    document.addEventListener('DOMContentLoaded', async function () {
        cacheElements();
        els.date.min = todayStr();
        $('#repDate').min = '';
        bindEvents();
        await loadHall();
        buildSeatMap();
        enableHallMotion();
        updateSummary();
        await Promise.all([loadBookings(), loadSummary(), loadMovies()]);
    });
})();
