'use strict';

const $ = selector => document.querySelector(selector);
const $$ = selector => document.querySelectorAll(selector);

function showMessage(text, failed = false, link = false) {
    const toast = $('.toast');
    toast.textContent = text;
    if (link) {
        const a = document.createElement('a');
        a.href = '/favorites';
        a.textContent = 'Перейти';
        a.className = 'under';
        toast.append(a);
    }
    toast.classList.toggle('bad', failed);
    toast.hidden = false;
    clearTimeout(toast.timer);
    toast.timer = setTimeout(() => toast.hidden = true, failed ? 7000 : 3200);
}
const toast = $('.toast');
if (toast && !toast.hidden) showMessage(toast.textContent, toast.classList.contains('bad'));

$$('[data-open]').forEach(button => button.addEventListener('click', () => {
    document.getElementById(button.dataset.open).showModal();
}));
$$('dialog').forEach(dialog => {
    dialog.querySelector('[data-close]').onclick = () => dialog.close();
    dialog.addEventListener('click', event => {
        if (event.target !== dialog) return;
        const rect = dialog.getBoundingClientRect();
        if (event.clientX < rect.left || event.clientX > rect.right ||
            event.clientY < rect.top || event.clientY > rect.bottom) dialog.close();
    });
});
$$('.currency select, .sort select').forEach(select => {
    select.onchange = () => select.form.requestSubmit();
});
$$('[data-confirm]').forEach(form => form.onsubmit = () => confirm(form.dataset.confirm));

const params = new URLSearchParams(location.search);
if (location.pathname === '/catalog') {
    $$('.navigation a').forEach(a => {
        const query = new URL(a.href).searchParams;
        if (query.size && [...query].every(([key, value]) => params.get(key) === value)) a.classList.add('active');
    });
}

// Листаем только при горизонтальном жесте, сохраняя вертикальную прокрутку.
function onSwipe(element, move) {
    let start;
    element.addEventListener('touchstart', event => {
        start = event.touches.length === 1 ? event.touches[0] : null;
    }, {passive: true});
    element.addEventListener('touchend', event => {
        if (!start) return;
        const dx = event.changedTouches[0].clientX - start.clientX;
        const dy = event.changedTouches[0].clientY - start.clientY;
        start = null;
        if (Math.abs(dx) > Math.max(45, Math.abs(dy) * 1.3)) {
            if (event.cancelable) event.preventDefault();
            move(-Math.sign(dx));
        }
    }, {passive: false});
}

const hero = $('.hero');
if (hero) {
    const slides = $$('.slide');
    const dots = $$('.dots button');
    const rotation = $('.rotation');
    const motion = matchMedia('(prefers-reduced-motion: reduce)');
    let active = 0;
    let timer;
    function selectSlide(index) {
        active = (index + slides.length) % slides.length;
        slides.forEach((slide, i) => slide.hidden = i !== active);
        dots.forEach((button, i) => button.setAttribute('aria-pressed', String(i === active)));
    }
    function setRotation(play) {
        clearInterval(timer);
        timer = null;
        rotation.hidden = false;
        rotation.setAttribute('aria-label', play ? 'Остановить смену коллекций' : 'Включить смену коллекций');
        rotation.querySelector('use').setAttribute('href', '/icons.svg?v=2#' + (play ? 'pause' : 'play'));
        if (play) timer = setInterval(() => {
            if (!document.hidden && !hero.matches(':hover') && !document.querySelector('dialog[open]')
                    && hero.getBoundingClientRect().bottom > 0) selectSlide(active + 1);
        }, 8500);
    }
    function choose(index) {
        setRotation(false);
        selectSlide(index);
    }
    rotation.onclick = () => setRotation(!timer);
    hero.addEventListener('focusin', event => {
        if (event.target !== rotation) setRotation(false);
    });
    motion.addEventListener('change', () => setRotation(!motion.matches));
    setRotation(!motion.matches);
    $('.back').onclick = () => choose(active - 1);
    $('.forward').onclick = () => choose(active + 1);
    dots.forEach((button, i) => button.onclick = () => choose(i));
    onSwipe(hero, direction => choose(active + direction));
}
const rail = $('.rail');
if (rail) {
    function scrollRail(direction) {
        const end = rail.scrollWidth - rail.clientWidth;
        const offset = rail.firstElementChild.offsetWidth + parseFloat(getComputedStyle(rail).columnGap);
        let left = rail.scrollLeft + direction * offset;
        if (direction > 0 && rail.scrollLeft >= end - 1) left = 0;
        if (direction < 0 && rail.scrollLeft <= 1) left = end;
        rail.scrollTo({left, behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'instant' : 'smooth'});
    }
    $('.rail-next').onclick = () => scrollRail(1);
    $('.rail-back').onclick = () => scrollRail(-1);
}

// Вставляем названия товаров как текст, в том числе в выпадающих подсказках.
const search = $('.search-line input');
if (search) {
    const list = $('.suggestions');
    let timer;
    search.addEventListener('input', () => {
        const query = search.value.trim();
        list.replaceChildren();
        clearTimeout(timer);
        if (!query) return;
        timer = setTimeout(async () => {
            try {
                const response = await fetch('/suggest?q=' + encodeURIComponent(query));
                if (!response.ok) return;
                const results = await response.json();
                if (search.value.trim() !== query) return;
                list.replaceChildren();
                if (!results.length) list.textContent = 'Ничего не найдено';
                results.forEach(product => {
                    const a = document.createElement('a');
                    const img = document.createElement('img');
                    const title = document.createElement('span');
                    const price = document.createElement('b');
                    a.href = '/products/' + product.id;
                    img.src = '/images/' + product.photo + '.png';
                    img.alt = '';
                    title.textContent = product.title;
                    price.textContent = product.price;
                    a.append(img, title, price);
                    list.append(a);
                });
            } catch {
                list.textContent = 'Поиск по нажатию Enter';
            }
        }, 170);
    });
}

$$('[data-like]').forEach(button => {
    button.addEventListener('click', async () => {
        button.disabled = true;
        try {
            const response = await fetch('/favorites/' + button.dataset.like, {
                method: 'POST',
                headers: {'X-CSRF-TOKEN': $('meta[name=csrf]').content}
            });
            if (!response.ok) throw new Error();
            const result = await response.json();
            const count = $('#like-count');
            count.textContent = result.count;
            count.hidden = !result.count;
            button.setAttribute('aria-pressed', String(result.selected));
            if (!result.selected && $('.favorites')) {
                button.closest('.card').remove();
                $('.empty').hidden = !!$('.favorites .card');
            }
            showMessage(result.selected ? 'Добавлено в избранное' : 'Удалено из избранного', false, result.selected);
        } catch {
            showMessage('Не удалось изменить избранное. Обновите страницу.', true);
        } finally {
            button.disabled = false;
        }
    });
});

const lookToggle = $('.look-toggle');
if (lookToggle && $('[data-look]')) {
    const photos = $$('[data-look]');
    photos.forEach(img => img.dataset.studio = img.src);
    function showModels(enabled) {
        lookToggle.setAttribute('aria-pressed', String(enabled));
        $('.product-grid').classList.toggle('on-model', enabled);
        photos.forEach(img => img.src = enabled ? img.dataset.look : img.dataset.studio);
    }
    lookToggle.hidden = false;
    lookToggle.onclick = () => {
        const enabled = lookToggle.getAttribute('aria-pressed') !== 'true';
        showModels(enabled);
        try { sessionStorage.setItem('look', String(enabled)); } catch { /* Хранилище отключено. */ }
    };
    try { if (sessionStorage.getItem('look') === 'true') showModels(true); } catch { /* Оставляем общий вид. */ }
}

const category = $('#category');
if (category) {
    function showSizes() {
        $$('[data-category]').forEach(group => {
            group.hidden = group.dataset.category !== category.value;
            group.querySelectorAll('input').forEach(input => input.disabled = group.hidden);
        });
    }
    category.onchange = showSizes;
    showSizes();
}
const editor = $('.editor');
if (editor) editor.addEventListener('submit', event => {
    const main = editor.elements.mainImage.files[0];
    const detail = editor.elements.detailImage.files[0];
    const look = editor.elements.lookImage.files[0];
    const box = editor.elements.boxImage.files[0];
    let warning = '';
    if (!main && !detail && !editor.elements.photo.value) warning = 'Выберите фото в библиотеке или загрузите два файла.';
    if (!!main !== !!detail || ((look || box) && !main)) warning = 'Загрузите основное фото и детали.';
    if ([main, detail, look, box].some(file => file?.size > 5 * 1024 * 1024)) warning = 'Файл не должен превышать 5 МБ.';
    if (warning) {
        event.preventDefault();
        showMessage(warning, true);
    }
});
const adminSearch = $('#admin-search');
if (adminSearch) adminSearch.oninput = () => {
    const query = adminSearch.value.trim().toLowerCase();
    $$('tbody tr').forEach(row => row.hidden = !row.innerText.toLowerCase().includes(query));
};
