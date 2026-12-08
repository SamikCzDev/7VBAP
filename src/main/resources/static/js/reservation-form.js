import { clearFormErrors, esc, formatPrice, formatTime, showFormErrors, today } from './ui.js';

/**
 * Reservation form shared by creating and editing.
 *
 * @param venue       the venue being booked; its price, opening hours and offered equipment are used
 * @param reservation the reservation being edited, or null for a new one
 * @param onSubmit    async function receiving the request body for the API
 */
export function reservationForm({ venue, reservation = null, submitLabel, onSubmit }) {
    const rented = new Map((reservation?.equipment ?? []).map(item => [item.equipmentId, item.quantity]));
    const form = document.createElement('form');
    form.className = 'form';
    form.noValidate = true;
    form.innerHTML = `
        <div class="form-row">
            <label>Date
                <input type="date" name="date" required min="${today()}"
                       value="${reservation ? reservation.startTime.split('T')[0] : today()}">
            </label>
            <label>From
                <input type="time" name="from" data-field="startTime" required step="1800"
                       value="${reservation ? formatTime(reservation.startTime) : formatTime(venue.opensAt)}">
            </label>
            <label>To
                <input type="time" name="to" data-field="endTime" required step="1800"
                       value="${reservation ? formatTime(reservation.endTime) : ''}">
            </label>
        </div>
        <div class="field" data-field="equipment">
            <label>Equipment for rent (pieces)</label>
            ${venue.equipment.length ? `
            <div class="form-row">
                ${venue.equipment.map(item => `
                    <label>${esc(item.name)} <span class="muted">· ${formatPrice(item.rentalPrice)}</span>
                        <input type="number" min="0" max="${item.totalQuantity}" step="1"
                               data-equipment="${item.id}" data-price="${item.rentalPrice}"
                               value="${rented.get(item.id) ?? 0}">
                    </label>`).join('')}
            </div>` : '<div class="muted">This venue does not offer any equipment.</div>'}
        </div>
        <label>Note
            <textarea name="note" maxlength="500">${esc(reservation?.note)}</textarea>
        </label>
        <div class="venue-meta">
            <span class="muted">Open ${formatTime(venue.opensAt)}–${formatTime(venue.closesAt)}</span>
            <span class="price" data-price-preview></span>
        </div>
        <div class="form-error" role="alert"></div>
        <div class="form-actions">
            <button type="submit">${esc(submitLabel)}</button>
        </div>`;

    const equipmentInputs = () => [...form.querySelectorAll('[data-equipment]')];

    function updatePrice() {
        const minutes = minutesBetween(form.elements.from.value, form.elements.to.value);
        const preview = form.querySelector('[data-price-preview]');
        if (!(minutes > 0)) {
            preview.textContent = '';
            return;
        }
        const rental = equipmentInputs()
            .reduce((sum, input) => sum + Number(input.dataset.price) * (Number(input.value) || 0), 0);
        preview.textContent = formatPrice(venue.hourlyPrice * minutes / 60 + rental);
    }

    form.addEventListener('input', updatePrice);
    form.addEventListener('submit', async event => {
        event.preventDefault();
        clearFormErrors(form);
        const { date, from, to, note } = form.elements;
        if (!date.value || !from.value || !to.value) {
            showFormErrors(form, { message: 'Fill in the date and the from/to times.' });
            return;
        }
        const payload = {
            venueId: venue.id,
            startTime: `${date.value}T${from.value}:00`,
            endTime: `${date.value}T${to.value}:00`,
            note: note.value,
            equipment: equipmentInputs()
                .filter(input => Number(input.value) > 0)
                .map(input => ({ equipmentId: Number(input.dataset.equipment), quantity: Number(input.value) })),
        };
        const button = form.querySelector('button[type=submit]');
        button.disabled = true;
        try {
            await onSubmit(payload);
        } catch (error) {
            showFormErrors(form, error);
        } finally {
            button.disabled = false;
        }
    });

    updatePrice();
    return form;
}

function minutesBetween(from, to) {
    if (!from || !to) {
        return 0;
    }
    const toMinutes = time => Number(time.slice(0, 2)) * 60 + Number(time.slice(3, 5));
    return toMinutes(to) - toMinutes(from);
}
