package org.example;

import org.agrona.DirectBuffer;
import org.agrona.MutableDirectBuffer;

/**
 * Off-heap представление одного уровня стакана
 * 
 * Структура данных в памяти:
 * [price: 8 bytes (long)][quantity: 8 bytes (long)] = 16 bytes total
 * 
 * Почему именно такая структура:
 * 1. Фиксированный размер - предсказуемая производительность
 * 2. Выравнивание по 8 байт - оптимально для 64-битных процессоров
 * 3. Простая структура - минимальный overhead при доступе
 * 4. Native endianness - максимальная скорость чтения/записи
 * 
 * Используется как utility класс с static методами для избежания
 * создания объектов в hot path (критично для HFT)
 */
public class OrderBookLevel {
    // Смещения полей в байтах от начала уровня
    private static final int PRICE_OFFSET = 0;      // Цена начинается с байта 0
    private static final int QUANTITY_OFFSET = 8;   // Объем начинается с байта 8
    
    // Общий размер одного уровня в байтах
    public static final int SIZE = 16;              // 8 + 8 = 16 байт

    /**
     * Записывает данные уровня в off-heap буфер
     * 
     * Использует прямую запись long значений в память без промежуточных объектов.
     * Критично для производительности - вызывается для каждого уровня каждого обновления.
     * 
     * @param buffer - Agrona MutableDirectBuffer для записи
     * @param offset - смещение в буфере, где начинается этот уровень
     * @param price - цена в наносекундах рубля (long для точности)
     * @param quantity - объем заявки
     */
    public static void encode(MutableDirectBuffer buffer, int offset, long price, long quantity) {
        // Прямая запись в память - самый быстрый способ
        buffer.putLong(offset + PRICE_OFFSET, price);
        buffer.putLong(offset + QUANTITY_OFFSET, quantity);
    }

    /**
     * Читает цену из off-heap буфера
     * 
     * @param buffer - Agrona DirectBuffer для чтения
     * @param offset - смещение уровня в буфере
     * @return цена в наносекундах рубля
     */
    public static long getPrice(DirectBuffer buffer, int offset) {
        return buffer.getLong(offset + PRICE_OFFSET);
    }

    /**
     * Читает объем из off-heap буфера
     * 
     * @param buffer - Agrona DirectBuffer для чтения
     * @param offset - смещение уровня в буфере
     * @return объем заявки
     */
    public static long getQuantity(DirectBuffer buffer, int offset) {
        return buffer.getLong(offset + QUANTITY_OFFSET);
    }

    /**
     * Проверяет, пустой ли уровень (цена и объем равны 0)
     * Полезно для определения реального количества уровней в стакане
     * 
     * @param buffer - буфер для чтения
     * @param offset - смещение уровня
     * @return true если уровень пустой
     */
    public static boolean isEmpty(DirectBuffer buffer, int offset) {
        return buffer.getLong(offset + PRICE_OFFSET) == 0 && 
               buffer.getLong(offset + QUANTITY_OFFSET) == 0;
    }

    /**
     * Очищает уровень, устанавливая цену и объем в 0
     * 
     * @param buffer - буфер для записи
     * @param offset - смещение уровня
     */
    public static void clear(MutableDirectBuffer buffer, int offset) {
        buffer.putLong(offset + PRICE_OFFSET, 0L);
        buffer.putLong(offset + QUANTITY_OFFSET, 0L);
    }
}
