'use strict';

// Миниатюры, основной снимок и окно увеличения используют один номер кадра.
const gallery = $('.gallery');
const thumbs = $$('.thumbs button');
const title = $('.main-image img').alt;
const zoom = $('#zoom');
const zoomPhoto = $('.zoom-photo');
let currentPhoto = 0;

function resetZoom() {
    zoomPhoto.setAttribute('aria-pressed', 'false');
    zoomPhoto.setAttribute('aria-label', 'Приблизить фото');
    zoomPhoto.querySelector('img').style.transformOrigin = 'center';
}

function selectPhoto(index) {
    currentPhoto = (index + thumbs.length) % thumbs.length;
    const selected = thumbs[currentPhoto];
    const label = selected.getAttribute('aria-label');
    thumbs.forEach(button => button.setAttribute('aria-pressed', String(button === selected)));
    resetZoom();
    $$('.main-image img, #zoom img').forEach(img => {
        img.src = selected.querySelector('img').src;
        img.alt = title + ', ' + label.toLowerCase();
    });
    $$('.photo-caption').forEach(caption => {
        caption.textContent = label + ' · ' + (currentPhoto + 1) + ' из ' + thumbs.length;
    });
}

selectPhoto(0);
thumbs.forEach((button, i) => button.onclick = () => selectPhoto(i));
$$('.gallery [data-step]').forEach(button => {
    button.onclick = () => selectPhoto(currentPhoto + Number(button.dataset.step));
});
gallery.addEventListener('keydown', event => {
    if (event.altKey || event.ctrlKey) return;
    if (event.key === 'ArrowLeft' || event.key === 'ArrowRight') {
        event.preventDefault();
        selectPhoto(currentPhoto + (event.key === 'ArrowRight' ? 1 : -1));
        if (event.target.closest('.thumbs')) thumbs[currentPhoto].focus();
    }
});
onSwipe($('.main-image'), direction => selectPhoto(currentPhoto + direction));
onSwipe(zoomPhoto, direction => selectPhoto(currentPhoto + direction));
zoom.addEventListener('close', resetZoom);
zoomPhoto.onclick = event => {
    if (zoomPhoto.getAttribute('aria-pressed') === 'true') return resetZoom();
    if (event.detail > 0) {
        const rect = zoomPhoto.getBoundingClientRect();
        const x = event.clientX - rect.left;
        const y = event.clientY - rect.top;
        zoomPhoto.querySelector('img').style.transformOrigin = x + 'px ' + y + 'px';
    }
    zoomPhoto.setAttribute('aria-pressed', 'true');
    zoomPhoto.setAttribute('aria-label', 'Уменьшить фото');
};

const sizes = $$('.sizes input');
sizes.forEach(input => input.onchange = () => {
    $('#stock').textContent = 'В наличии: ' + input.dataset.stock + ' шт.';
});

const guide = $('#ring-guide');
if (guide) {
    const form = guide.querySelector('form');
    const result = form.querySelector('output');
    const choose = form.querySelector('button');
    let match;
    form.elements.girth.oninput = event => {
        match = null;
        choose.disabled = true;
        choose.textContent = 'Выбрать размер';
        const value = event.target.value.trim().replace(',', '.');
        if (!/^\d{1,3}(\.\d{1,2})?$/.test(value) || Number(value) <= 0) {
            result.textContent = value ? 'Введите обхват в миллиметрах, например 53,4.' : 'Здесь появится примерный размер.';
            return;
        }
        // Диаметр округляем до ближайшей половины миллиметра.
        const diameter = Math.round(Number(value) / Math.PI * 2) / 2;
        match = Array.from(sizes).find(input => Number(input.value) === diameter);
        if (!match) {
            result.textContent = 'Такого размера у этой модели нет. Проверьте обхват по таблице.';
            return;
        }
        const label = match.value.replace('.', ',');
        if (match.disabled) {
            result.textContent = 'Ваш примерный размер ' + label + '. Сейчас его нет в наличии.';
            return;
        }
        result.textContent = 'Примерный размер кольца ' + label + '. В наличии ' + match.dataset.stock + ' шт.';
        choose.textContent = 'Выбрать ' + label;
        choose.disabled = false;
    };
    form.addEventListener('submit', event => {
        event.preventDefault();
        if (!match || match.disabled) return;
        guide.close();
        match.click();
        match.focus();
    });
}
