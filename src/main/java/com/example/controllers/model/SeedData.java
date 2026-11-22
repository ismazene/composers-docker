package com.example.controllers.model;

import static com.example.controllers.model.Instrumentation.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Datos iniciales que se guardan en los CSV la primera vez que arranca la aplicación. */
public final class SeedData {
    private SeedData() { }

    private static final String YT = "https://www.youtube.com/results?search_query=";
    private static final String COMMONS = "https://commons.wikimedia.org/wiki/Special:FilePath/";

    public static List<Composer> composers() {
        return List.of(
            new Composer("Frédéric Chopin", "Frédéric François Chopin",
                "Pianista y compositor polaco del Romanticismo, famoso por sus obras para piano solo.",
                LocalDate.of(1810, 3, 1), LocalDate.of(1849, 10, 17), "Polaca", "Żelazowa Wola", "París",
                COMMONS + "Frederic_Chopin_photo.jpeg"),
            new Composer("Wolfgang Amadeus Mozart", "Johannes Chrysostomus Wolfgangus Theophilus Mozart",
                "Compositor austriaco del Clasicismo, prolífico en ópera, sinfonía y música de cámara.",
                LocalDate.of(1756, 1, 27), LocalDate.of(1791, 12, 5), "Austriaca", "Salzburgo", "Viena",
                COMMONS + "Croce-Mozart-Lange.jpg"),
            new Composer("Gustav Mahler", "Gustav Mahler",
                "Compositor y director de orquesta austro-bohemio, figura del postromanticismo.",
                LocalDate.of(1860, 7, 7), LocalDate.of(1911, 5, 18), "Austriaca", "Kaliště", "Viena", null),
            new Composer("Ólafur Arnalds", "Ólafur Arnalds",
                "Compositor y multiinstrumentista islandés que mezcla música clásica y electrónica.",
                LocalDate.of(1986, 11, 3), null, "Islandesa", "Mosfellsbær", null, null),
            new Composer("Dmitri Shostakovich", "Dmitri Dmítrievich Shostakóvich",
                "Compositor soviético, autor de 15 sinfonías y 15 cuartetos de cuerda.",
                LocalDate.of(1906, 9, 25), LocalDate.of(1975, 8, 9), "Rusa", "San Petersburgo", "Moscú", null),
            new Composer("Claude Debussy", "Achille-Claude Debussy",
                "Compositor francés, figura central del impresionismo musical.",
                LocalDate.of(1862, 8, 22), LocalDate.of(1918, 3, 25), "Francesa", "Saint-Germain-en-Laye", "París", null),
            new Composer("Johann Sebastian Bach", "Johann Sebastian Bach",
                "Compositor alemán del Barroco, maestro del contrapunto.",
                LocalDate.of(1685, 3, 31), LocalDate.of(1750, 7, 28), "Alemana", "Eisenach", "Leipzig", null),
            new Composer("Hans Zimmer", "Hans Florian Zimmer",
                "Compositor alemán de bandas sonoras de cine.",
                LocalDate.of(1957, 9, 12), null, "Alemana", "Fráncfort del Meno", null, null),
            new Composer("John Williams", "John Towner Williams",
                "Compositor y director estadounidense, autor de célebres bandas sonoras.",
                LocalDate.of(1932, 2, 8), null, "Estadounidense", "Nueva York", null, null),
            new Composer("Franz Liszt", "Franz Liszt",
                "Pianista y compositor húngaro del Romanticismo.",
                LocalDate.of(1811, 10, 22), LocalDate.of(1886, 7, 31), "Húngara", "Raiding", "Bayreuth", null),
            new Composer("Franz Schubert", "Franz Peter Schubert",
                "Compositor austriaco, maestro del lied.",
                LocalDate.of(1797, 1, 31), LocalDate.of(1828, 11, 19), "Austriaca", "Viena", "Viena", null),
            new Composer("Robert Schumann", "Robert Alexander Schumann",
                "Compositor alemán del Romanticismo.",
                LocalDate.of(1810, 6, 8), LocalDate.of(1856, 7, 29), "Alemana", "Zwickau", "Endenich", null),
            new Composer("Ludwig van Beethoven", "Ludwig van Beethoven",
                "Compositor alemán, puente entre el Clasicismo y el Romanticismo.",
                LocalDate.of(1770, 12, 16), LocalDate.of(1827, 3, 26), "Alemana", "Bonn", "Viena", null),
            new Composer("Arvo Pärt", "Arvo Pärt",
                "Compositor estonio asociado al minimalismo sacro.",
                LocalDate.of(1935, 9, 11), null, "Estonia", "Paide", null, null));
    }

    /** Las fechas de estreno son aproximadas (solo se conoce el año: se usa el 1 de enero). */
    public static List<MusicalPiece> pieces() {
        List<MusicalPiece> l = new ArrayList<>();
        add(l, "Nocturno Op. 9 n.º 2", "Frédéric Chopin", 1832, PIANO);
        add(l, "Balada n.º 1", "Frédéric Chopin", 1835, PIANO);
        add(l, "Estudio Revolucionario", "Frédéric Chopin", 1831, PIANO);
        add(l, "Una pequeña serenata nocturna", "Wolfgang Amadeus Mozart", 1787, ORCHESTRA, "Eine kleine Nachtmusik");
        add(l, "Requiem", "Wolfgang Amadeus Mozart", 1791, VOCAL);
        add(l, "Sinfonía n.º 40", "Wolfgang Amadeus Mozart", 1788, ORCHESTRA);
        add(l, "Sinfonía n.º 5", "Gustav Mahler", 1902, ORCHESTRA);
        add(l, "Sinfonía n.º 2 Resurrección", "Gustav Mahler", 1894, ORCHESTRA, "Resurrection");
        add(l, "Near Light", "Ólafur Arnalds", 2013, CHAMBER);
        add(l, "So Close", "Ólafur Arnalds", 2015, PIANO);
        add(l, "Sinfonía n.º 5", "Dmitri Shostakovich", 1937, ORCHESTRA);
        add(l, "Preludios y fugas Op. 87", "Dmitri Shostakovich", 1951, PIANO, "24 Preludes and Fugues");
        add(l, "Clair de lune", "Claude Debussy", 1905, PIANO, "Suite bergamasque: Claro de luna");
        add(l, "Preludio a la siesta de un fauno", "Claude Debussy", 1894, ORCHESTRA, "Prélude à l'après-midi d'un faune");
        add(l, "Pelléas et Mélisande", "Claude Debussy", 1902, STAGE);
        add(l, "Conciertos de Brandeburgo", "Johann Sebastian Bach", 1721, ORCHESTRA, "Brandenburg Concertos");
        add(l, "Variaciones Goldberg", "Johann Sebastian Bach", 1741, PIANO, "Goldberg Variations");
        add(l, "Suite para violonchelo n.º 1", "Johann Sebastian Bach", 1720, SOLO, "Cello Suite No. 1");
        add(l, "Misa en si menor", "Johann Sebastian Bach", 1749, VOCAL, "Mass in B minor");
        add(l, "Time", "Hans Zimmer", 2010, ORCHESTRA, "Inception");
        add(l, "Cornfield Chase", "Hans Zimmer", 2014, OTHER, "Interstellar");
        add(l, "Main Title (Star Wars)", "John Williams", 1977, ORCHESTRA, "Star Wars Theme");
        add(l, "Tema de La lista de Schindler", "John Williams", 1993, CHAMBER, "Schindler's List Theme");
        add(l, "Liebestraum n.º 3", "Franz Liszt", 1850, PIANO, "Sueño de amor");
        add(l, "Rapsodia húngara n.º 2", "Franz Liszt", 1851, PIANO, "Hungarian Rhapsody No. 2");
        add(l, "Ave María", "Franz Schubert", 1825, VOCAL);
        add(l, "El quinteto de la trucha", "Franz Schubert", 1819, CHAMBER, "Trout Quintet", "Forellenquintett");
        add(l, "Escenas de niños", "Robert Schumann", 1838, PIANO, "Kinderszenen");
        add(l, "Concierto para piano en la menor", "Robert Schumann", 1845, ORCHESTRA);
        add(l, "Sonata n.º 14 Claro de luna", "Ludwig van Beethoven", 1802, PIANO,
            "Sonata No. 14 in C-sharp minor", "Clair de lune", "Moonlight Sonata");
        add(l, "Sinfonía n.º 9", "Ludwig van Beethoven", 1824, ORCHESTRA, "Oda a la alegría");
        add(l, "Spiegel im Spiegel", "Arvo Pärt", 1978, CHAMBER);
        add(l, "Fratres", "Arvo Pärt", 1977, CHAMBER);
        for (int i = 0; i < l.size(); i++) l.get(i).setId(i + 1);
        return l;
    }

    private static void add(List<MusicalPiece> l, String title, String composer, int year, Instrumentation ins, String... alt) {
        String query = (composer + " " + title).replace(' ', '+');
        l.add(new MusicalPiece(title, composer, LocalDate.of(year, 1, 1), ins, List.of(alt), YT + query));
    }
}
