import { api } from '../api.js';
import { SURFACES, esc, formatPrice, formatTime, pagination, quote, reportError } from '../ui.js';

const PAGE_SIZE = 6;
const SORTS = {
    'name,asc': 'Name A–Z',
    'hourlyPrice,asc': 'Cheapest first',
    'hourlyPrice,desc': 'Most expensive first',
    'capacity,desc': 'Largest capacity',
    'city,asc': 'City A–Z',
};

export async function renderVenues(container) {
    const [sports, equipment] = await Promise.all([api.sports.list(), api.equipment.list()]);
    const options = items => items.map(item => `<option>${esc(item.name)}</option>`).join('');

    container.innerHTML = `
        <div class="page-head">
            <div>
                <h1>Venues</h1>
                <p class="muted">Pick a court, pitch or hall and book a time slot.</p>
            </div>
        </div>
        <form class="card filters" novalidate>
            <div class="form-row">
                <label>City contains
                    <input name="city" placeholder="e.g. Ostrava">
                </label>
                <label>Sport
                    <select name="sport"><option value="">Any</option>${options(sports)}</select>
                </label>
                <label>Equipment for rent
                    <select name="equipment"><option value="">Any</option>${options(equipment)}</select>
                </label>
                <label>Max price (CZK/h)
                    <input name="maxPrice" type="number" min="0" step="10">
                </label>
                <label>Type
                    <select name="indoor">
                        <option value="">Indoor and outdoor</option>
                        <option value="true">Indoor only</option>
                        <option value="false">Outdoor only</option>
                    </select>
                </label>
                <label>Sort by
                    <select name="sort">
                        ${Object.entries(SORTS).map(([value, label]) => `<option value="${value}">${label}</option>`).join('')}
                    </select>
                </label>
            </div>
            <label>Custom filter expression <span class="muted">(optional, combined with the fields above using AND)</span>
                <input name="expression" class="mono" spellcheck="false"
                       placeholder="(surface eq CLAY OR surface eq GRASS) AND capacity ge 4">
            </label>
            <div class="form-actions">
                <span class="filter-expression spacer" data-expression></span>
                <button type="button" class="secondary" data-reset>Clear</button>
                <button type="submit">Search</button>
            </div>
        </form>
        <div data-results></div>`;

    const form = container.querySelector('form');
    const results = container.querySelector('[data-results]');

    async function load(page = 0) {
        const filter = buildFilter(form);
        container.querySelector('[data-expression]').textContent =
            filter ? `filter=${filter}` : 'no filter';
        try {
            const data = await api.venues.page({ filter, page, size: PAGE_SIZE, sort: form.elements.sort.value });
            results.replaceChildren(venueGrid(data.content), pagination(data, load));
        } catch (error) {
            reportError(error);
        }
    }

    form.addEventListener('submit', event => {
        event.preventDefault();
        load();
    });
    form.querySelectorAll('select').forEach(select => select.addEventListener('change', () => load()));
    form.querySelector('[data-reset]').addEventListener('click', () => {
        form.reset();
        load();
    });

    await load();
}

/** Turns the form values into an advanced filter expression of the API. */
function buildFilter(form) {
    const { city, sport, equipment, maxPrice, indoor, expression } = form.elements;
    const conditions = [];
    if (city.value.trim()) {
        conditions.push(`city ct ${quote(city.value.trim())}`);
    }
    if (sport.value) {
        conditions.push(`sports cv ${quote(sport.value)}`);
    }
    if (equipment.value) {
        conditions.push(`equipment cv ${quote(equipment.value)}`);
    }
    if (maxPrice.value) {
        conditions.push(`hourlyPrice le ${Number(maxPrice.value)}`);
    }
    if (indoor.value) {
        conditions.push(`indoor eq ${indoor.value}`);
    }
    if (expression.value.trim()) {
        conditions.push(`(${expression.value.trim()})`);
    }
    return conditions.join(' AND ');
}

function venueGrid(venues) {
    const grid = document.createElement('div');
    if (venues.length === 0) {
        grid.className = 'card empty';
        grid.textContent = 'No venue matches the filter.';
        return grid;
    }
    grid.className = 'grid';
    grid.innerHTML = venues.map(venue => `
        <a class="card venue-card" href="#/venues/${venue.id}">
            <h2>${esc(venue.name)}</h2>
            <div class="muted">${esc(venue.address)}, ${esc(venue.city)}</div>
            <div class="tags">
                ${venue.sports.map(sport => `<span class="tag">${esc(sport.name)}</span>`).join('')}
                <span class="tag neutral">${SURFACES[venue.surface] ?? esc(venue.surface)}</span>
                <span class="tag neutral">${venue.indoor ? 'Indoor' : 'Outdoor'}</span>
            </div>
            <div class="muted small-text">${venue.equipment.length
                ? `For rent: ${venue.equipment.map(item => esc(item.name)).join(', ')}`
                : 'No equipment for rent'}</div>
            <div class="venue-meta">
                <span class="muted">${formatTime(venue.opensAt)}–${formatTime(venue.closesAt)} · up to ${venue.capacity} people</span>
                <span class="price">${formatPrice(venue.hourlyPrice)} <small>/ h</small></span>
            </div>
        </a>`).join('');
    return grid;
}
