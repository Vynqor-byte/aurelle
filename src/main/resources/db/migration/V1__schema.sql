create table customers (
    id bigint generated always as identity primary key,
    email varchar(160) not null unique,
    name varchar(70) not null,
    password_hash varchar(100) not null,
    admin boolean not null default false,
    enabled boolean not null default true
);

create table products (
    id bigint generated always as identity primary key,
    version bigint not null default 0,
    title varchar(100) not null,
    category varchar(30) not null,
    metal varchar(30) not null,
    stone varchar(70) not null,
    description varchar(1200) not null,
    photo varchar(100) not null,
    collection_name varchar(60) not null,
    price integer not null check (price between 1 and 10000000),
    discount integer not null default 0 check (discount between 0 and 80),
    novelty boolean not null default false,
    visible boolean not null default true
);

create table stock (
    product_id bigint not null references products,
    size_label varchar(20) not null,
    quantity integer not null check (quantity >= 0),
    primary key(product_id, size_label)
);

create table favorites (
    customer_id bigint not null references customers,
    product_id bigint not null references products,
    primary key(customer_id, product_id)
);

create table reviews (
    id bigint generated always as identity primary key,
    product_id bigint not null references products,
    customer_id bigint not null references customers,
    rating integer not null check (rating between 1 and 5),
    body varchar(1000) not null,
    created_at timestamp with time zone not null,
    unique(product_id, customer_id)
);

create table shop_orders (
    id bigint generated always as identity primary key,
    customer_id bigint not null references customers,
    created_at timestamp with time zone not null,
    status varchar(30) not null,
    recipient varchar(70) not null,
    phone varchar(30) not null,
    address varchar(240) not null,
    currency varchar(3) not null check (currency in ('RUB','USD')),
    usd_rate numeric(12,4) not null check (usd_rate > 0),
    shipping integer not null check (shipping >= 0)
);

create table order_items (
    order_id bigint not null references shop_orders,
    line_no integer not null,
    product_id bigint not null references products,
    title varchar(100) not null,
    photo varchar(100) not null,
    size_label varchar(20) not null,
    unit_price integer not null check (unit_price > 0),
    quantity integer not null check (quantity > 0),
    primary key(order_id, line_no)
);

create index orders_by_customer on shop_orders(customer_id, created_at desc);
create index visible_by_category on products(category) where visible;
