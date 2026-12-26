-- Учебные запросы. Все операции только читают данные.
-- 1. Число моделей, вариантов и изделий. Для исходного набора получим 36, 114, 627.
select count(distinct p.id) as models, count(*) as variants, sum(s.quantity) as units
from products p
join stock s on s.product_id = p.id
where p.visible;

-- 2. Сравните с вкладкой «Склад» в панели управления.
select p.category, count(distinct p.id) as models, count(*) as variants,
       count(*) filter (where s.quantity = 0) as sold_out, sum(s.quantity) as units
from products p
join stock s on s.product_id = p.id
where p.visible
group by p.category
order by units desc, p.category;

-- 3. Найдите кольцо AU-1. Посмотрите остаток размера 17 до оформления, после и после отмены.
select p.title, s.size_label, s.quantity
from products p join stock s on p.id = s.product_id
where p.id = 1 and s.size_label = '17';

-- 4. Исходная цена каждой позиции в рублях сохраняется даже после смены цены в каталоге.
select o.id, o.status, o.currency, i.title, i.size_label, i.unit_price, i.quantity,
       i.unit_price * i.quantity as line_rub, p.price as current_list_price_rub
from shop_orders o
join order_items i on o.id = i.order_id
join products p on p.id = i.product_id
order by o.id desc, i.line_no;

-- 5. Итоги заказов в выбранной валюте, включая доставку один раз за заказ.
select o.id, o.currency, o.status,
       case when o.currency = 'USD'
            then sum(round(i.unit_price / o.usd_rate, 2) * i.quantity) + round(o.shipping / o.usd_rate, 2)
            else sum(i.unit_price * i.quantity) + o.shipping
       end as total
from shop_orders o join order_items i on o.id = i.order_id
group by o.id order by o.id desc;

-- 6. LEFT JOIN сохранит в выборке модели без отзывов.
select p.id, p.title, count(r.id) as reviews, round(avg(r.rating), 1) as rating
from products p left join reviews r on r.product_id = p.id
where p.visible group by p.id
order by rating desc nulls last, p.id;
