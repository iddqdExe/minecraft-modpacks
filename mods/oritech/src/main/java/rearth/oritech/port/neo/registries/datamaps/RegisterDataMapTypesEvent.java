package rearth.oritech.port.neo.registries.datamaps;

/** Регистрация типов data maps, как событие NeoForge; на Fabric вызывается один раз при запуске мода. */
public class RegisterDataMapTypesEvent {
    public void register(DataMapType<?, ?> type) {
        DataMaps.register(type);
    }
}
