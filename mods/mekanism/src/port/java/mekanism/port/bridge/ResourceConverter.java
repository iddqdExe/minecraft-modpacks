package mekanism.port.bridge;

import mekanism.port.neo.transfer.resource.Resource;

/** Пересчёт ресурса Mekanism в вариант Fabric и обратно; {@link #scale} — единиц Fabric в одной единице Mekanism. */
interface ResourceConverter<R extends Resource, V> {
    V toVariant(R resource);

    R toResource(V variant);

    R emptyResource();

    long scale();
}
