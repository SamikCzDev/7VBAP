import { api } from '../api.js';
import { SURFACES, esc, formDialog, formatPrice, formatTime, pagination, reportError, toast } from '../ui.js';
import { reservationTable } from './reservations.js';

const PAGE_SIZE = 10;

const TABS = {
    venues: { label: 'Venues', render: venuesTab },
    sports: { label: 'Sports', render: sportsTab },
    equipment: { label: 'Equipment', render: equipmentTab },
    reservations: { label: 'Reservations', render: reservationsTab },
    users: { label: 'Users', render: usersTab },
};

export async function renderAdmin(container) {
    container.innerHTML = `
        <div class="page-head"><h1>Administration</h1></div>
        <div class="tabs" role="tablist">
            ${Object.entries(TABS).map(([key, tab]) =>
                `<button role="tab" data-tab="${key}">${tab.label}</button>`).join('')}
        </div>
        <div data-panel></div>`;
    const panel = container.querySelector('[data-panel]');

    async function show(key) {
        container.querySelectorAll('[data-tab]').forEach(button =>
            button.classList.toggle('active', button.dataset.tab === key));
        panel.replaceChildren();
        try {
            await TABS[key].render(panel);
        } catch (error) {
            reportError(error);
        }
    }

    container.querySelector('.tabs').addEventListener('click', event => {
        if (event.target.dataset.tab) {
            show(event.target.dataset.tab);
        }
    });
    await show('venues');
}

/** Confirms and performs a deletion; an error (e.g. 409) is shown as a toast. */
async function confirmDelete(label, remove, reload) {
    if (!confirm(`Really delete "${label}"?`)) {
        return;
    }
    try {
        await remove();
        toast('Deleted');
        await reload();
    } catch (error) {
        reportError(error);
    }
}

/** Wires buttons carrying data-action to handlers; the record is looked up by data-id. */
function bindRowActions(element, items, handlers) {
    element.addEventListener('click', event => {
        const button = event.target.closest('button[data-action]');
        if (button) {
            handlers[button.dataset.action](items.find(item => item.id === Number(button.dataset.id)));
        }
    });
}

const rowActions = id => `
    <td class="actions">
        <button class="secondary small" data-action="edit" data-id="${id}">Edit</button>
        <button class="danger small" data-action="delete" data-id="${id}">Delete</button>
    </td>`;

/** Checkboxes for choosing several records (sports or equipment of a venue). */
const checkboxes = (name, items, selectedIds) => `
    <div class="checks">
        ${items.map(item => `
            <label><input type="checkbox" name="${name}" value="${item.id}"
                ${selectedIds.has(item.id) ? 'checked' : ''}>${esc(item.name)}</label>`).join('')}
    </div>`;

// ---------- venues ----------

async function venuesTab(panel) {
    const [sports, equipment] = await Promise.all([api.sports.list(), api.equipment.list()]);

    async function load(page = 0) {
        const data = await api.venues.page({ page, size: PAGE_SIZE, sort: 'name,asc' });
        const reload = () => load(data.page).catch(reportError);
        const card = document.createElement('div');
        card.className = 'card table-wrap';
        card.innerHTML = `
            <div class="form-actions" style="margin-bottom:.5rem">
                <button data-new>+ New venue</button>
            </div>
            <table>
                <thead><tr><th>Name</th><th>City</th><th>Sports</th><th>Equipment for rent</th>
                    <th>Open</th><th class="num">Price / h</th><th></th></tr></thead>
                <tbody>${data.content.map(venue => `
                    <tr>
                        <td>${esc(venue.name)}<br>
                            <span class="muted">${SURFACES[venue.surface] ?? esc(venue.surface)}</span></td>
                        <td>${esc(venue.city)}</td>
                        <td>${venue.sports.map(sport => esc(sport.name)).join(', ')}</td>
                        <td>${venue.equipment.map(item => esc(item.name)).join(', ') || '–'}</td>
                        <td class="nowrap">${formatTime(venue.opensAt)}–${formatTime(venue.closesAt)}</td>
                        <td class="num nowrap">${formatPrice(venue.hourlyPrice)}</td>
                        ${rowActions(venue.id)}
                    </tr>`).join('')}</tbody>
            </table>`;
        card.querySelector('[data-new]').addEventListener('click', () => venueDialog(null, sports, equipment, reload));
        bindRowActions(card, data.content, {
            edit: venue => venueDialog(venue, sports, equipment, reload),
            delete: venue => confirmDelete(venue.name, () => api.venues.remove(venue.id), reload),
        });
        panel.replaceChildren(card, pagination(data, nextPage => load(nextPage).catch(reportError)));
    }

    await load();
}

function venueDialog(venue, sports, equipment, reload) {
    const selectedSports = new Set((venue?.sports ?? []).map(sport => sport.id));
    const selectedEquipment = new Set((venue?.equipment ?? []).map(item => item.id));
    formDialog({
        title: venue ? 'Edit venue' : 'New venue',
        fields: `
            <label>Name <input name="name" value="${esc(venue?.name)}"></label>
            <div class="form-row">
                <label>Address <input name="address" value="${esc(venue?.address)}"></label>
                <label>City <input name="city" value="${esc(venue?.city)}"></label>
            </div>
            <div class="form-row">
                <label>Surface
                    <select name="surface">
                        ${Object.entries(SURFACES).map(([value, label]) =>
                            `<option value="${value}" ${venue?.surface === value ? 'selected' : ''}>${label}</option>`).join('')}
                    </select>
                </label>
                <label>Capacity <input name="capacity" type="number" min="1" value="${venue?.capacity ?? ''}"></label>
                <label>Price / h <input name="hourlyPrice" type="number" min="0" step="0.01" value="${venue?.hourlyPrice ?? ''}"></label>
            </div>
            <div class="form-row">
                <label>Opens at <input name="opensAt" type="time" value="${venue ? formatTime(venue.opensAt) : '08:00'}"></label>
                <label>Closes at <input name="closesAt" type="time" value="${venue ? formatTime(venue.closesAt) : '20:00'}"></label>
                <label>Type
                    <select name="indoor">
                        <option value="true" ${venue?.indoor ? 'selected' : ''}>Indoor</option>
                        <option value="false" ${venue && !venue.indoor ? 'selected' : ''}>Outdoor</option>
                    </select>
                </label>
            </div>
            <div class="field" data-field="sportIds">
                <label>Sports</label>
                ${checkboxes('sportIds', sports, selectedSports)}
            </div>
            <div class="field" data-field="equipmentIds">
                <label>Equipment for rent at this venue</label>
                ${equipment.length
                    ? checkboxes('equipmentIds', equipment, selectedEquipment)
                    : '<div class="muted">No equipment exists yet – add some on the Equipment tab.</div>'}
            </div>`,
        onSubmit: async data => {
            const number = name => (data.get(name) === '' ? null : Number(data.get(name)));
            const payload = {
                name: data.get('name'),
                address: data.get('address'),
                city: data.get('city'),
                surface: data.get('surface'),
                indoor: data.get('indoor') === 'true',
                capacity: number('capacity'),
                hourlyPrice: number('hourlyPrice'),
                opensAt: data.get('opensAt') || null,
                closesAt: data.get('closesAt') || null,
                sportIds: data.getAll('sportIds').map(Number),
                equipmentIds: data.getAll('equipmentIds').map(Number),
            };
            await (venue ? api.venues.update(venue.id, payload) : api.venues.create(payload));
            toast('Venue saved');
            await reload();
        },
    });
}

// ---------- catalogs: sports and equipment ----------

async function sportsTab(panel) {
    await catalogTab(panel, {
        resource: api.sports,
        newLabel: '+ New sport',
        columns: [{ title: 'Name', cell: sport => esc(sport.name) }],
        dialogTitle: sport => (sport ? 'Edit sport' : 'New sport'),
        fields: sport => `<label>Name <input name="name" value="${esc(sport?.name)}"></label>`,
        toPayload: data => ({ name: data.get('name') }),
    });
}

async function equipmentTab(panel) {
    await catalogTab(panel, {
        resource: api.equipment,
        newLabel: '+ New equipment',
        columns: [
            { title: 'Name', cell: item => esc(item.name) },
            { title: 'Rental / piece', cell: item => formatPrice(item.rentalPrice), numeric: true },
            { title: 'Pieces in total', cell: item => item.totalQuantity, numeric: true },
        ],
        dialogTitle: item => (item ? 'Edit equipment' : 'New equipment'),
        fields: item => `
            <label>Name <input name="name" value="${esc(item?.name)}"></label>
            <div class="form-row">
                <label>Rental / piece <input name="rentalPrice" type="number" min="0" step="0.01" value="${item?.rentalPrice ?? ''}"></label>
                <label>Pieces in total <input name="totalQuantity" type="number" min="0" step="1" value="${item?.totalQuantity ?? ''}"></label>
            </div>`,
        toPayload: data => ({
            name: data.get('name'),
            rentalPrice: data.get('rentalPrice') === '' ? null : Number(data.get('rentalPrice')),
            totalQuantity: data.get('totalQuantity') === '' ? null : Number(data.get('totalQuantity')),
        }),
    });
}

/** Generic management of a simple catalog (a list plus a dialog for creating and editing). */
async function catalogTab(panel, { resource, newLabel, columns, dialogTitle, fields, toPayload }) {
    async function load() {
        const items = await resource.list();
        const reload = () => load().catch(reportError);
        const edit = item => formDialog({
            title: dialogTitle(item),
            fields: fields(item),
            onSubmit: async data => {
                await (item ? resource.update(item.id, toPayload(data)) : resource.create(toPayload(data)));
                toast('Saved');
                await reload();
            },
        });

        const card = document.createElement('div');
        card.className = 'card table-wrap';
        card.innerHTML = `
            <div class="form-actions" style="margin-bottom:.5rem"><button data-new>${newLabel}</button></div>
            <table>
                <thead><tr>
                    ${columns.map(column => `<th class="${column.numeric ? 'num' : ''}">${column.title}</th>`).join('')}
                    <th></th>
                </tr></thead>
                <tbody>${items.map(item => `
                    <tr>
                        ${columns.map(column => `<td class="${column.numeric ? 'num' : ''}">${column.cell(item)}</td>`).join('')}
                        ${rowActions(item.id)}
                    </tr>`).join('')}</tbody>
            </table>`;
        card.querySelector('[data-new]').addEventListener('click', () => edit(null));
        bindRowActions(card, items, {
            edit,
            delete: item => confirmDelete(item.name, () => resource.remove(item.id), reload),
        });
        panel.replaceChildren(card);
    }

    await load();
}

// ---------- all reservations ----------

async function reservationsTab(panel) {
    panel.innerHTML = `
        <form class="card filters" novalidate>
            <label>Filter expression
                <input name="filter" class="mono" spellcheck="false"
                       placeholder="status eq CONFIRMED AND (city eq 'Ostrava' OR totalPrice gt 1000)">
            </label>
            <div class="form-actions">
                <span class="muted spacer">Fields: id, status, startTime, endTime, totalPrice, venueId, venueName,
                    city, userEmail, equipment (cv)</span>
                <button type="submit">Filter</button>
            </div>
        </form>
        <div data-results></div>`;
    const form = panel.querySelector('form');
    const results = panel.querySelector('[data-results]');

    async function load(page = 0) {
        try {
            const data = await api.reservations.page({
                filter: form.elements.filter.value.trim(), page, size: PAGE_SIZE, sort: 'startTime,desc',
            });
            results.replaceChildren(
                reservationTable(data.content, { showUser: true, onChanged: () => load(data.page) }),
                pagination(data, load));
        } catch (error) {
            reportError(error);
        }
    }

    form.addEventListener('submit', event => {
        event.preventDefault();
        load();
    });
    await load();
}

// ---------- users ----------

async function usersTab(panel) {
    async function load(page = 0) {
        const data = await api.users.page({ page, size: PAGE_SIZE, sort: 'email,asc' });
        const card = document.createElement('div');
        card.className = 'card table-wrap';
        card.innerHTML = `
            <table>
                <thead><tr><th>E-mail</th><th>Name</th><th>Role</th></tr></thead>
                <tbody>${data.content.map(user => `
                    <tr>
                        <td>${esc(user.email)}</td>
                        <td>${esc(user.fullName)}</td>
                        <td><span class="tag ${user.role === 'ADMIN' ? '' : 'neutral'}">${user.role}</span></td>
                    </tr>`).join('')}</tbody>
            </table>`;
        panel.replaceChildren(card, pagination(data, nextPage => load(nextPage).catch(reportError)));
    }

    await load();
}
