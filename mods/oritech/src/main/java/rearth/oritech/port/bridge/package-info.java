/**
 * Мосты между хранилищами Oritech (API NeoForge из {@code rearth.oritech.port.neo}) и хранилищами Fabric:
 * Fabric Transfer API для предметов и жидкостей, Team Reborn Energy для энергии.
 * Жидкости: в Oritech mB, в Fabric капли, 1 mB = 81 капля; дробные mB не передаются.
 * Обёртки разворачиваются: мост туда и обратно возвращает исходный объект.
 */
package rearth.oritech.port.bridge;
