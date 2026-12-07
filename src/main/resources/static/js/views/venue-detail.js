import { api } from '../api.js';
import { session } from '../session.js';
import { reservationForm } from '../reservation-form.js';
import { SURFACES, esc, formatPrice, formatTime, reportError, toast, today } from '../ui.js';

export async function renderVenueDetail(container, id) {
    const [venue, equipment] = await Promise.all([api.venues.get(id), api.equipment.list()]);

    container.innerHTML = `
        <p><a href="#/">← Zpět na seznam</a></p>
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
                <h2>O sportovišti</h2>
                <div class="tags">
                    ${venue.sports.map(sport => `<span class="tag">${esc(sport.name)}</span>`).join('')}
                    <span class="tag neutral">${SURFACES[venue.surface] ?? esc(venue.surface)}</span>
                    <span class="tag neutral">${venue.indoor ? 'Kryté' : 'Venkovní'}</span>
                    <span class="tag neutral">až ${venue.capacity} osob</span>
                </div>
                <h2 style="margin-top:1.25rem">Obsazenost <span class="muted" data-day></span></h2>
                <div data-availability></div>
            </section>
            <section class="card">
                <h2>Nová rezervace</h2>
                <div data-booking></div>
            </section>
        </div>`;

    const availability = container.querySelector('[data-availability]');
    const booking = container.querySelector('[data-booking]');

    async function loadAvailability(date) {
        try {
            const data = await api.venues.availability(venue.id, date);
            container.querySelector('[data-day]').textContent = `· ${date.split('-').reverse().join('. ')}`;
            availability.innerHTML = timeline(data);
        } catch (error) {
            reportError(error);
        }
    }

    if (!session.isLoggedIn) {
        booking.innerHTML = `
            <p class="muted">Pro vytvoření rezervace se nejprve přihlaste.</p>
            <a class="button" href="#/login">Přihlásit se</a>`;
        await loadAvailability(today());
        return;
    }

    const form = reservationForm({
        venue,
        equipment,
        submitLabel: 'Zarezervovat',
        onSubmit: async payload => {
            const created = await api.reservations.create(payload);
            toast(`Rezervace vytvořena · ${formatPrice(created.totalPrice)}`);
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

/** Časová osa dne: zelená = volno, červená = obsazeno. */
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
        ? `Obsazeno: ${data.occupied.map(slot => `${formatTime(slot.from)}–${formatTime(slot.to)}`).join(', ')}`
        : 'Celý den je volný.';
    return `
        <div class="timeline">${segments}</div>
        <div class="timeline-scale"><span>${formatTime(data.opensAt)}</span><span>${formatTime(data.closesAt)}</span></div>
        <p class="muted" style="margin-top:.5rem">${list}</p>
        <div class="legend">
            <span><i style="background:var(--accent-soft);border:1px solid #b9d8c6"></i>volno</span>
            <span><i style="background:#d9695f"></i>obsazeno</span>
        </div>`;
}
