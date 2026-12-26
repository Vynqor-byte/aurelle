package ru.aurelle.web;

/** Ошибка в данных формы, которую можно показать покупателю. */
public class ShopException extends RuntimeException {
    public ShopException(String message) {
        super(message);
    }
}
