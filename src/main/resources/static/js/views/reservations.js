import { api } from '../api.js';
import { reservationForm } from '../reservation-form.js';
import { closeDialog, esc, formatDate, formatPrice, formatTime, openDialog, pagination, reportError, toast } from '../ui.js';

const PAGE_SIZE = 8;

export async function renderReservations(container) {
    container.innerHTML = `
        <div class="page-head">
            <div>
                <h1>Moje rezervace</h1>
                <p class="muted">Nadcházející rezervace můžete upravit nebo zrušit.</p>
            </div>
            <span class="spacer"></span>
            <label>Stav
                <select data-status>
                    <option value="">Všechny</option>
                    <option value="status eq CONFIRMED">Potvrzené</option>
                    <option value="status eq CANCELLED">Zrušené</option>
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
 * Tabulka rezervací s akcemi; používá ji i administrace.
 *
 * @param showUser  zobrazit sloupec s e-mailem uživatele
 * @param onChanged zavolá se po úpravě nebo zrušení rezervace
 */
export function reservationTable(reservations, { showUser = false, onChanged }) {
    const wrap = document.createElement('div');
    if (reservations.length === 0) {
        wrap.className = 'card empty';
        wrap.textContent = 'Žádné rezervace.';
        return wrap;
    }
    wrap.className = 'card table-wrap';
    wrap.innerHTML = `
        <table>
            <thead>
                <tr>
                    <th>Termín</th><th>Sportoviště</th>${showUser ? '<th>Uživatel</th>' : ''}
                    <th>Vybavení</th><th class="num">Cena</th><th>Stav</th><th></th>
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
                if (confirm('Opravdu chcete rezervaci zrušit?')) {
                    await api.reservations.remove(reservation.id);
                    toast('Rezervace zrušena');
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
        ? '<span class="tag cancelled">Zrušená</span>'
        : past ? '<span class="tag past">Proběhlá</span>' : '<span class="tag">Potvrzená</span>';
    const equipment = reservation.equipment
        .map(item => `${item.quantity}× ${esc(item.equipmentName)}`).join(', ') || '–';
    const actions = cancelled || past ? '' : `
        <button class="secondary small" data-action="edit" data-id="${reservation.id}">Upravit</button>
        <button class="danger small" data-action="cancel" data-id="${reservation.id}">Zrušit</button>`;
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
    const [venue, equipment] = await Promise.all([
        api.venues.get(reservation.venueId), api.equipment.list()]);
    const content = document.createElement('div');
    content.innerHTML = `<h2>Úprava rezervace · ${esc(venue.name)}</h2>`;
    const form = reservationForm({
        venue,
        equipment,
        reservation,
        submitLabel: 'Uložit změny',
        onSubmit: async payload => {
            await api.reservations.update(reservation.id, payload);
            closeDialog();
            toast('Rezervace upravena');
            onChanged();
        },
    });
    const close = document.createElement('button');
    close.type = 'button';
    close.className = 'secondary';
    close.textContent = 'Zavřít';
    close.addEventListener('click', closeDialog);
    form.querySelector('.form-actions').prepend(close);
    content.append(form);
    openDialog(content);
}
