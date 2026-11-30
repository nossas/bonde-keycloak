(() => {
    // Textos traduzidos vêm do template, nos atributos data-* da tag <script>.
    const text = document.currentScript.dataset;
    const state = document.getElementById('state');
    const input = document.getElementById('city');
    if (!state || !input) return;

    const API = 'https://servicodados.ibge.gov.br/api/v1/localidades';
    const saved = input.value.trim();
    const select = document.createElement('select');
    for (const attr of ['id', 'name', 'class', 'aria-invalid']) {
        if (input.hasAttribute(attr)) select.setAttribute(attr, input.getAttribute(attr));
    }
    select.required = input.required;

    let current = input;
    let allCities;
    let showingAll = false;
    let lastRequest = 0;

    const show = (field) => {
        if (field !== current) {
            current.replaceWith(field);
            current = field;
        }
    };
    const normalize = (text) => text.normalize('NFD').replace(/\p{Diacritic}/gu, '').trim().toLowerCase();

    async function fetchCities(path, uf) {
        const response = await fetch(`${API}${path}?orderBy=nome&view=nivelado`,
            { referrerPolicy: 'no-referrer', signal: AbortSignal.timeout(10000) });
        if (!response.ok) throw new Error(`HTTP ${response.status}`);
        const cities = (await response.json())
            .map((city) => ({ name: city['municipio-nome'], uf: uf || city['UF-sigla'] }));
        if (!cities.length || !cities[0].name) throw new Error('lista vazia ou em formato inesperado');
        return cities;
    }

    function fill(cities, selected) {
        const options = cities.map(({ name, uf }) => {
            const option = new Option(showingAll ? `${name} - ${uf}` : name, name);
            option.dataset.uf = uf;
            return option;
        });
        select.replaceChildren(new Option(text.placeholder, ''), ...options);
        select.disabled = false;
        const matches = options.filter((o) => selected && normalize(o.value) === normalize(selected));
        select.selectedIndex = matches.length === 1 ? options.indexOf(matches[0]) + 1 : 0;
    }

    async function load(selected) {
        const request = ++lastRequest;
        const uf = state.value;
        show(select);
        select.replaceChildren(new Option(text.loading, ''));
        select.disabled = true;
        try {
            let cities;
            if (!uf) {
                cities = allCities ??= await fetchCities('/municipios');
            } else {
                cities = allCities?.filter((city) => city.uf === uf)
                    ?? await fetchCities(`/estados/${encodeURIComponent(uf)}/municipios`, uf);
            }
            if (request !== lastRequest) return;
            showingAll = !uf;
            fill(cities, selected);
            if (showingAll && select.value) state.value = select.selectedOptions[0].dataset.uf;
        } catch (error) {
            if (request !== lastRequest) return;
            console.warn('Lista de cidades indisponível:', error);
            input.value = selected;
            show(input);
        }
    }

    select.addEventListener('change', () => {
        if (showingAll && select.value) state.value = select.selectedOptions[0].dataset.uf;
    });

    select.addEventListener('blur', () => {
        if (!showingAll || !select.value) return;
        const name = select.value;
        showingAll = false;
        fill(allCities.filter((city) => city.uf === state.value), name);
    });

    state.addEventListener('change', () => load(''));
    load(saved);
})();
