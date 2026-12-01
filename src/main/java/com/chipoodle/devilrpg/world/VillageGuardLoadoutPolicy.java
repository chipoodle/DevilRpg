package com.chipoodle.devilrpg.world;

/**
 * <b>Dotación inicial de la guardia fundadora</b> (contrato puro, sin mundo).
 *
 * <p><b>Por qué existe:</b> la remesa inicial del almacén entregaba <b>2 escudos</b> para una aldea que puede
 * alinear <b>4 puestos de guardia</b> ({@code VillageManager.esGuardiaFundadora(villager, index, slot)} usa los
 * slots 0..3): la mitad de los espadachines no podía bloquear nunca, aunque el escudo es su herramienta defensiva.
 * El herrero sigue fabricando los que falten, pero la defensa que nace con el pueblo ya no nace coja.
 *
 * <p>Se expresa como una regla de <b>un escudo por puesto de guardia</b> (cota superior: los arqueros no usan
 * escudo, así que con cualquier composición de espadachines/arqueros hay escudo para cada espadachín). Es la
 * costura que permite probar el número sin un contenedor ni un {@code ServerLevel}.
 */
public final class VillageGuardLoadoutPolicy {

    /** Puestos de guardia fundadores de una aldea ({@code esGuardiaFundadora} 0..3). */
    public static final int PUESTOS_DE_GUARDIA = 4;

    /** Un escudo por puesto: cota superior segura para cualquier composición de espadachines/arqueros. */
    public static final int ESCUDOS_POR_PUESTO = 1;

    private VillageGuardLoadoutPolicy() {
    }

    /** Escudos que entrega la remesa inicial del almacén. */
    public static int escudosIniciales() {
        return PUESTOS_DE_GUARDIA * ESCUDOS_POR_PUESTO;
    }
}
