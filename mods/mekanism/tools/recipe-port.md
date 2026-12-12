# Адаптация рецептов Mekanism 10.8.0

## API

- Исходные классы ингредиентов и кодеки находятся в `original/src/api/java/mekanism/api/recipes`.
  `SizedIngredient.NESTED_CODEC` принимает отсутствие `count` как единицу. Явное количество должно быть положительным.
- У химикатов сохранены `SimpleChemicalIngredient`, `CompoundChemicalIngredient`, `IntersectionChemicalIngredient`,
  `DifferenceChemicalIngredient`, `CustomDisplayChemicalIngredient`. Выбор типа делает исходный `ChemicalIngredientCreator` в ядре.
  Для `mekanism:compound` употребляется `children` с разрешённым алиасом `ingredients`, для `mekanism:intersection` —
  `children`, для `mekanism:difference` — `base` и `subtracted`. При передаче по сети оригинал разворачивает
  составное условие в список допустимых химикатов.
- Эквиваленты `CompoundIngredient`, `DataComponentIngredient` и `DifferenceIngredient` делегируют проверку
  и сериализацию типам Fabric. Когда ингредиент требует полного сравнения, `ItemStackIngredient` проверяет стек
  с компонентами. Для сообщения о пустом теге class tweaker открывает `Ingredient.values`.
- Шим `OrHolderSet` разрешает теги при чтении, удаляя повторы. В рецептах из нескольких тегов используется
  `fabric:any`, который сохраняет ссылки на теги при записи. `FluidStackSlotDisplay` сохраняет компоненты
  и количество из шаблона жидкости в mB.

## Ядро

- `MekanismRecipeType` и `IMekanismRecipeTypeProvider` запрашивают `SynchronizedRecipes` через Fabric Recipe API.
  На сервере доступны все рецепты менеджера, на клиенте — синхронизированная часть.
  При вызове без мира используется активный сервер через `ServerLifecycleHooks`.
  Без мира и без локального сервера запрос возвращает пустой список. Клиентский поиск в таком контексте
  и подписки на синхронизацию ещё предстоит проверить.
- Отдельные категории рецептов сохранены. Fabric не расширяет перечисление `RecipeBookType`,
  поэтому состояние кнопок фильтра и видимости книги временно общее с печью.
- `ItemInputCache` индексирует предметы из `Ingredient.items()` для простых условий. Публичный Fabric API
  не раскрывает дочерние элементы `fabric:any` и точный патч для индексации. Для сложных условий
  с компонентами используется исходный перебор `complexRecipes` с проверкой полного стека.
  При совпадении нескольких рецептов порядок выбора может отличаться от оптимизации NeoForge.
  В `ComponentSensitiveInputCache` исправлено сохранение новой карты при добавлении второго совпадения.
- Условия загрузки `mekanism:condition_exists` и `mekanism:mod_version_loaded` регистрируются через
  Fabric Resource Conditions. Минимальную версию сравнивает Fabric Loader. Для нестандартных
  версий порядок может отличаться от Maven.
- Для `MekanismShapedRecipe` class tweaker открывает поле шаблона ванильного рецепта.
  При переносе и очистке компонентов учитываются добавленные и удалённые значения патча.
  `ResultSlotMixin` публикует серверное событие `PlayerEvent.ItemCraftedEvent` после `onCraftedBy`,
  до расхода предметов. В оригинале обходная логика `BinInsertRecipe` подписана на это событие
  только при наличии FastWorkbench. Эту интеграцию отдельно не проверяли.

## Проверки

В задаче `portTest` набор `IngredientPortTest` проверяет JSON и сетевой кодек оригинального
`ItemStackIngredient`, отказ от нулевого и отрицательного количества, чтение старого имени
`ingredients` без подавления ошибок `children` и работу наборов держателей с пересекающимися
тегами. Для проверки полного выбора типа химического ингредиента нужен зарегистрированный
сервис `MekanismAccess` вместе с реестрами ядра.

## Меню и сеть

- `ContainerProvider` реализует `ExtendedMenuProvider<byte[]>`, а `BaseMekanismContainerType`
  наследует `ExtendedMenuType`. Fabric сначала назначает серверному игроку новое меню. Затем
  исходный `writeClientSideData` пишет данные для фабрики клиента. Для машин позиция блока
  по-прежнему предшествует дополнительным полям. Копия ограничена 1 МиБ, буфер освобождается
  и при ошибке. У `ModuleTweakerContainer` нет данных открытия, ему оставлен ванильный
  `SimpleMenuProvider`.
- Метод с произвольным объектом `MekanismContainerType.create(int, Inventory, Object)`
  переименован в `createServerMenu` из-за совпадения стираемых сигнатур с методом Fabric.
  Основная фабрика `create(Object)` не изменилась. Значение `resetMousePosition` передаётся
  через `shouldCloseCurrentScreen`. Для проверки экипировки и значков используются методы
  ванильных слотов. NeoForge-хук `isSameInventory` сохранён как метод самого слота.
- Список пакетов, порядок свойств и логика `MekanismContainer`, `PacketUpdateContainer`
  остаются в исходниках Mekanism. Для загрузки `SyncableStreamCodec` копия создаётся через
  `FriendlyByteBufUtil`, для чтения — через двухаргументный `RegistryFriendlyByteBuf`.
- При инициализации мода нужно вызвать `RegisterPayloadHandlersEvent.register(modEventBus)`
  после создания `PacketHandler`, а при клиентской инициализации — `ClientPayloadHandlers.registerAll()`.
  При подключении Fabric запускает конфигурационный обмен `mekanism:network_version`.
  Проверяется трёхкомпонентная версия исходного `BasePacketHandler`. Отсутствие обработчика
  версии или несовпадение строки завершают подключение. После подтверждения запускается
  исходная `SyncAllSecurityData`. Клиентские обработчики конфигурации не обращаются к игроку.
- `MenuNetworkPortTest` проверяет кодек версии, порядок полей данных открытия, предел размера
  и освобождение буфера при исключении. Проверка соединения, экрана и полноты синхронизации
  реального меню с клиентом отложена.
