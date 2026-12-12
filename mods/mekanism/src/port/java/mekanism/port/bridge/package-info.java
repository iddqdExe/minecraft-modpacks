/**
 * Мосты между хранилищами Mekanism (API NeoForge из {@code mekanism.port.neo}) и хранилищами Fabric:
 * Fabric Transfer API для предметов и жидкостей, Team Reborn Energy для энергии.
 * Жидкости: в Mekanism mB, в Fabric капли, 1 mB = 81 капля; дробные mB не передаются.
 * Обёртки разворачиваются: мост туда и обратно возвращает исходный объект.
 */
package mekanism.port.bridge;
