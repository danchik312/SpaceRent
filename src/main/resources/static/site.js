// The same filters work on the public catalog and staff pages.
function value(id) {
    const field = document.getElementById(id);
    if (!field) return '';
    return field.value.trim();
}

function matchesFilters(card) {
    const data = card.dataset;
    const search = value('search').toLowerCase();

    if (!card.textContent.toLowerCase().includes(search)) return false;
    if (value('kind') && data.kind !== value('kind')) return false;
    if (value('status') && data.status !== value('status')) return false;
    if (value('max') && Number(data.rent) > Number(value('max'))) return false;
    if (value('min') && Number(data.area) < Number(value('min'))) return false;
    return true;
}

function compareCards(first, second) {
    const sort = value('sort');
    const a = first.dataset;
    const b = second.dataset;

    if (sort === 'area') return b.area - a.area;
    if (sort === 'rent') return a.rent - b.rent;
    if (sort === 'high') return b.rent - a.rent;
    if (sort === 'title') {
        const left = first.querySelector('h3').textContent;
        const right = second.querySelector('h3').textContent;
        return left.localeCompare(right);
    }
    return a.id.localeCompare(b.id, 'en', {numeric: true});
}

const cards = document.getElementById('cards');
if (cards) {
    const list = Array.from(cards.querySelectorAll('article'));
    const filter = document.getElementById('status');
    if (filter) {
        const statuses = new Set();
        for (const card of list) statuses.add(card.dataset.status);
        for (const status of statuses) filter.add(new Option(status, status));
    }

    function refresh() {
        let shown = 0;
        list.sort(compareCards);
        for (const card of list) {
            card.hidden = !matchesFilters(card);
            if (!card.hidden) shown++;
            cards.append(card);
        }
        const count = document.getElementById('count');
        count.textContent = shown + ' of ' + list.length + ' records';
        if (!shown) count.textContent = 'No matching records';
    }

    document.querySelector('.tools').addEventListener('input', refresh);
    refresh();
}

const estimate = document.querySelector('#estimate');
if (estimate) {
    const form = estimate.closest('form');
    function total() {
        const cost = form.elements.months.value * form.elements.rent.value;
        estimate.textContent = 'Total · ' + cost.toLocaleString('en-US',{maximumFractionDigits:2}) + ' KGS';
    }
    form.addEventListener('input',total);
    total();
}

const incoming = document.getElementById('incoming');
if (incoming) {
    incoming.style.display = 'none';
    setInterval(async () => {
        try {
            const response = await fetch('/manager/pending', {cache: 'no-store'});
            if (!response.ok || response.redirected) return;
            const count = await response.json();
            if (count > Number(incoming.dataset.pending)) {
                incoming.hidden = false;
                incoming.style.display = 'inline-block';
                incoming.textContent = 'New requests · Open inbox (' + count + ')';
            }
        } catch { /* Retry on the next poll. */ }
    }, 15000);
}
