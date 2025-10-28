package com.example.appmobile.ui

import androidx.annotation.DrawableRes

/**
 * Represents a highlighted discovery that can be showcased for a world region.
 */
data class RegionDiscovery(
    val regionName: String,
    val highlight: String,
    val era: String,
    val description: String,
    @DrawableRes val imageRes: Int? = null
)

/**
 * Забезпечує добірки відкриттів для регіонів, що відображаються на карті світу.
 * Каталог наразі містить приклади для держав Південної Америки з набору GeoJSON.
 */
object RegionDiscoveryCatalog {

    private val regionDiscoveries: Map<String, List<RegionDiscovery>> = mapOf(
        "ARG" to listOf(
            RegionDiscovery(
                regionName = "Патагонія",
                highlight = "Край вітрів та льодовиків",
                era = "Сучасність",
                description = "Патагонія вабить мандрівників засніженими Андами, блакитними льодовиками та легендами про вогняні етнічні племена."
            ),
            RegionDiscovery(
                regionName = "Танго Буенос-Айреса",
                highlight = "Світова столиця танцю",
                era = "ХХ століття",
                description = "У кварталах Сан-Тельмо та Ла-Бока народилося танго, яке стало символом пристрасті та ритму Аргентини."
            )
        ),
        "BOL" to listOf(
            RegionDiscovery(
                regionName = "Салар-де-Уюні",
                highlight = "Найбільше соляне озеро",
                era = "Плейстоцен",
                description = "Солончак Уюні сяє дзеркальним відображенням неба та зберігає запаси літію, що живлять сучасні технології."
            )
        ),
        "BRA" to listOf(
            RegionDiscovery(
                regionName = "Амазонія",
                highlight = "Легендарні джунглі",
                era = "Доісторія",
                description = "Амазонський тропічний ліс є домом для тисяч унікальних видів, що формують легенди корінних народів та баланс клімату планети."
            ),
            RegionDiscovery(
                regionName = "Карнавал у Ріо",
                highlight = "Свято самби",
                era = "ХХ століття",
                description = "Яскравий карнавал з гучними школами самби перетворив Ріо-де-Жанейро на світову столицю радості."
            )
        ),
        "CHL" to listOf(
            RegionDiscovery(
                regionName = "Пустеля Атакама",
                highlight = "Найсухіший куточок Землі",
                era = "Сучасність",
                description = "Атакама – ідеальне місце для астрономії та спостереження за нічним небом завдяки надзвичайній прозорості атмосфери."
            )
        ),
        "COL" to listOf(
            RegionDiscovery(
                regionName = "Легенда Ельдорадо",
                highlight = "Золота спадщина муїсків",
                era = "XVI століття",
                description = "Озеро Гуатавіта надихнуло легенду про Ельдорадо, де правитель покривав себе золотим пилом перед зануренням у священну воду."
            )
        ),
        "ECU" to listOf(
            RegionDiscovery(
                regionName = "Галапагоські острови",
                highlight = "Лабораторія еволюції",
                era = "XIX століття",
                description = "Спостереження Чарльза Дарвіна на Галапагосах допомогли сформувати теорію природного добору та змінити науку назавжди."
            )
        ),
        "FLK" to listOf(
            RegionDiscovery(
                regionName = "Фолклендські береги",
                highlight = "Королівство пінгвінів",
                era = "Сучасність",
                description = "На Фолклендських островах мешкають колонії королівських та папуанських пінгвінів, які мирно сусідять з вітряними маяками."
            )
        ),
        "GUY" to listOf(
            RegionDiscovery(
                regionName = "Водоспад Кайетур",
                highlight = "Велич гаянської природи",
                era = "Сучасність",
                description = "Один з найпотужніших одиночних водоспадів світу гуде в глибині гаянських джунглів, відлякуючи легендарного духа Маконаїму."
            )
        ),
        "PER" to listOf(
            RegionDiscovery(
                regionName = "Мачу-Пікчу",
                highlight = "Загадка інків",
                era = "XV століття",
                description = "Священне місто інків височіє над Андською долиною та зберігає у своїх терасах знання про гармонію з природою."
            )
        ),
        "PRY" to listOf(
            RegionDiscovery(
                regionName = "Єсуїтські місії",
                highlight = "Кам'яні міста тропіків",
                era = "XVII століття",
                description = "Руїни місій Ла-Санта-Трінідад та Хесус-дель-Таваренґе свідчать про співіснування гваранí та європейських ченців."
            )
        ),
        "SUR" to listOf(
            RegionDiscovery(
                regionName = "Парамарибо",
                highlight = "Місто дерев'яних соборів",
                era = "ХХ століття",
                description = "Столиця Суринаму славиться яскравими дерев'яними будівлями та багатомовною культурою, що поєднує карибські й голландські традиції."
            )
        ),
        "URY" to listOf(
            RegionDiscovery(
                regionName = "Колонія-дель-Сакраменто",
                highlight = "Порт з португальським шармом",
                era = "XVIII століття",
                description = "Кам'яні вулиці та форти Колонії зберігають пам'ять про суперництво Іспанії та Португалії за контроль над Ріо-де-ла-Платою."
            )
        ),
        "VEN" to listOf(
            RegionDiscovery(
                regionName = "Сальто-Анхель",
                highlight = "Найвищий водоспад планети",
                era = "Сучасність",
                description = "Вода Сальто-Анхель падає з висоти майже кілометра, створюючи туман, який живить барвисті орхідеї тепуїв."
            )
        )
    )

    private val regionNames: Map<String, String> = mapOf(
        "ARG" to "Аргентина",
        "BOL" to "Болівія",
        "BRA" to "Бразилія",
        "CHL" to "Чилі",
        "COL" to "Колумбія",
        "ECU" to "Еквадор",
        "FLK" to "Фолклендські острови",
        "GUY" to "Гаяна",
        "PER" to "Перу",
        "PRY" to "Парагвай",
        "SUR" to "Суринам",
        "URY" to "Уругвай",
        "VEN" to "Венесуела"
    )

    fun getDiscoveries(regionId: String?): List<RegionDiscovery> {
        if (regionId.isNullOrBlank()) return emptyList()
        return regionDiscoveries[regionId].orEmpty()
    }

    fun getRegionDisplayName(regionId: String): String? {
        if (regionId.isBlank()) return null
        return regionNames[regionId]
    }
}
