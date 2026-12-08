import { api } from '../api.js';
import { reservationForm } from '../reservation-form.js';
import { closeDialog, esc, formatDate, formatPrice, formatTime, openDialog, pagination, reportError, toast } from '../ui.js';

const PAGE_SIZE = 8;

export async function renderReservations(container) {
    container.innerHTML = `
        <div class="page-head">
            <div>
                <h1>My reservations</h1>
                <p class="muted">Upcoming reservations can be changed or cancelled.</p>
            </div>
            <span class="spacer"></span>
            <label>Status
                <select data-status>
                    <option value="">All</option>
                    <option value="status eq CONFIRMED">Confirmed</option>
                    <option value="status eq CANCELLED">Cancelled</option>
                </select>
            </label>
        </div>
        <div data-results></div>`;

    const results = container.querySelector('[data-results]');
    const status = container.querySelector('[data-status]');
    let currentPage = 0;

    async function load(page = 0) {
        currentPage = page;
        try {
            const data = await api.reservations.page({
                filter: status.value, page, size: PAGE_SIZE, sort: 'startTime,desc',
            });
            results.replaceChildren(
                reservationTable(data.content, { onChanged: () => load(currentPage) }),
                pagination(data, load));
        } catch (error) {
            reportError(error);
        }
    }

    status.addEventListener('change', () => load());
    await load();
}

/**
 * Table of reservations with actions; also used by the administration.
 *
 * @param showUser  show a column with the user's e-mail
 * @param onChanged called after a reservation is changed or cancelled
 */
export function reservationTable(reservations, { showUser = false, onChanged }) {
    const wrap = document.createElement('div');
    if (reservations.length === 0) {
        wrap.className = 'card empty';
        wrap.textContent = 'No reservations.';
        return wrap;
    }
    wrap.className = 'card table-wrap';
    wrap.innerHTML = `
        <table>
            <thead>
                <tr>
                    <th>Date</th><th>Venue</th>${showUser ? '<th>User</th>' : ''}
                    <th>Equipment</th><th class="num">Price</th><th>Status</th><th></th>
                </tr>
            </thead>
            <tbody>${reservations.map(reservation => row(reservation, showUser)).join('')}</tbody>
        </table>`;

    wrap.addEventListener('click', async event => {
        const button = event.target.closest('button[data-action]');
        if (!button) {
            return;
        }
        const reservation = reservations.find(item => item.id === Number(button.dataset.id));
        try {
            if (button.dataset.action === 'cancel') {
                if (confirm('Do you really want to cancel this reservation?')) {
                    await api.reservations.remove(reservation.id);
                    toast('Reservation cancelled');
                    onChanged();
                }
            } else {
                await openEditDialog(reservation, onChanged);
            }
        } catch (error) {
            reportError(error);
        }
    });
    return wrap;
}

function row(reservation, showUser) {
    const cancelled = reservation.status === 'CANCELLED';
    const past = new Date(reservation.startTime) <= new Date();
    const state = cancelled
        ? '<span class="tag cancelled">Cancelled</span>'
        : past ? '<span class="tag past">Past</span>' : '<span class="tag">Confirmed</span>';
    const equipment = reservation.equipment
        .map(item => `${item.quantity}× ${esc(item.equipmentName)}`).join(', ') || '–';
    const actions = cancelled || past ? '' : `
        <button class="secondary small" data-action="edit" data-id="${reservation.id}">Edit</button>
        <button class="danger small" data-action="cancel" data-id="${reservation.id}">Cancel</button>`;
    return `
        <tr>
            <td>${formatDate(reservation.startTime)}<br>
                <span class="muted">${formatTime(reservation.startTime)}–${formatTime(reservation.endTime)}</span></td>
            <td><a href="#/venues/${reservation.venueId}">${esc(reservation.venueName)}</a>
                ${reservation.note ? `<br><span class="muted">${esc(reservation.note)}</span>` : ''}</td>
            ${showUser ? `<td>${esc(reservation.userEmail)}</td>` : ''}
            <td>${equipment}</td>
            <td class="num">${formatPrice(reservation.totalPrice)}</td>
            <td>${state}</td>
            <td class="actions">${actions}</td>
        </tr>`;
}

async function openEditDialog(reservation, onChanged) {
    const venue = await api.venues.get(reservation.venueId);
    const content = document.createElement('div');
    content.innerHTML = `<h2>Edit reservation · ${esc(venue.name)}</h2>`;
    const form = reservationForm({
        venue,
        reservation,
        submitLabel: 'Save changes',
        onSubmit: async payload => {
            await api.reservations.update(reservation.id, payload);
            closeDialog();
            toast('Reservation updated');
            onChanged();
        },
    });
    const close = document.createElement('button');
    close.type = 'button';
    close.className = 'secondary';
    close.textContent = 'Close';
    close.addEventListener('click', closeDialog);
    form.querySelector('.form-actions').prepend(close);
    content.append(form);
    openDialog(content);
}
