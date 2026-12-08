import { api } from '../api.js';
import { session } from '../session.js';
import { reservationForm } from '../reservation-form.js';
import { SURFACES, esc, formatPrice, formatTime, reportError, toast, today } from '../ui.js';

export async function renderVenueDetail(container, id) {
    const venue = await api.venues.get(id);

    container.innerHTML = `
        <p><a href="#/">← Back to the list</a></p>
        <div class="page-head">
            <div>
                <h1>${esc(venue.name)}</h1>
                <p class="muted">${esc(venue.address)}, ${esc(venue.city)}</p>
            </div>
            <span class="spacer"></span>
            <span class="price">${formatPrice(venue.hourlyPrice)} <small>/ h</small></span>
        </div>
        <div class="two-col">
            <section class="card">
                <h2>About the venue</h2>
                <div class="tags">
                    ${venue.sports.map(sport => `<span class="tag">${esc(sport.name)}</span>`).join('')}
                    <span class="tag neutral">${SURFACES[venue.surface] ?? esc(venue.surface)}</span>
                    <span class="tag neutral">${venue.indoor ? 'Indoor' : 'Outdoor'}</span>
                    <span class="tag neutral">up to ${venue.capacity} people</span>
                </div>
                <h2 class="section-title">Equipment for rent</h2>
                ${venue.equipment.length ? `
                <div class="tags">
                    ${venue.equipment.map(item =>
                        `<span class="tag neutral">${esc(item.name)} · ${formatPrice(item.rentalPrice)}</span>`).join('')}
                </div>` : '<p class="muted">This venue does not offer any equipment.</p>'}
                <h2 class="section-title">Availability <span class="muted" data-day></span></h2>
                <div data-availability></div>
            </section>
            <section class="card">
                <h2>New reservation</h2>
                <div data-booking></div>
            </section>
        </div>`;

    const availability = container.querySelector('[data-availability]');
    const booking = container.querySelector('[data-booking]');

    async function loadAvailability(date) {
        try {
            const data = await api.venues.availability(venue.id, date);
            container.querySelector('[data-day]').textContent = `· ${date.split('-').reverse().join('/')}`;
            availability.innerHTML = timeline(data);
        } catch (error) {
            reportError(error);
        }
    }

    if (!session.isLoggedIn) {
        booking.innerHTML = `
            <p class="muted">Log in to create a reservation.</p>
            <a class="button" href="#/login">Log in</a>`;
        await loadAvailability(today());
        return;
    }

    const form = reservationForm({
        venue,
        submitLabel: 'Book',
        onSubmit: async payload => {
            const created = await api.reservations.create(payload);
            toast(`Reservation created · ${formatPrice(created.totalPrice)}`);
            location.hash = '#/reservations';
        },
    });
    booking.append(form);
    form.elements.date.addEventListener('change', () => {
        if (form.elements.date.value) {
            loadAvailability(form.elements.date.value);
        }
    });
    await loadAvailability(form.elements.date.value);
}

/** Timeline of the day: green = free, red = occupied. */
function timeline(data) {
    const toMinutes = time => Number(time.slice(0, 2)) * 60 + Number(time.slice(3, 5));
    const open = toMinutes(data.opensAt);
    const span = toMinutes(data.closesAt) - open;
    const segments = data.occupied.map(slot => {
        const left = (toMinutes(slot.from) - open) / span * 100;
        const width = (toMinutes(slot.to) - toMinutes(slot.from)) / span * 100;
        return `<div class="busy" style="left:${left}%;width:${width}%"
                     title="${formatTime(slot.from)}–${formatTime(slot.to)}"></div>`;
    }).join('');
    const list = data.occupied.length
        ? `Occupied: ${data.occupied.map(slot => `${formatTime(slot.from)}–${formatTime(slot.to)}`).join(', ')}`
        : 'The whole day is free.';
    return `
        <div class="timeline">${segments}</div>
        <div class="timeline-scale"><span>${formatTime(data.opensAt)}</span><span>${formatTime(data.closesAt)}</span></div>
        <p class="muted" style="margin-top:.5rem">${list}</p>
        <div class="legend">
            <span><i style="background:var(--accent-soft);border:1px solid #b9d8c6"></i>free</span>
            <span><i style="background:#d9695f"></i>occupied</span>
        </div>`;
}
