package rearth.oritech.port.bridge;

import rearth.oritech.port.neo.transfer.resource.Resource;

/** Пересчёт ресурса Oritech в вариант Fabric и обратно; {@link #scale} — единиц Fabric в одной единице Oritech. */
interface ResourceConverter<R extends Resource, V> {
    V toVariant(R resource);

    R toResource(V variant);

    R emptyResource();

    long scale();
}
