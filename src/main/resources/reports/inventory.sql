select p.category,
       count(distinct p.id) as models,
       count(*) as variants,
       count(*) filter (where s.quantity = 0) as sold_out,
       sum(s.quantity) as units
from products p
join stock s on s.product_id = p.id
where p.visible
group by p.category
order by units desc, p.category;
