package com.josue.gastos;

/**
 * Modelo puro del diagrama EER que muestra la app (v2.0).
 *
 * La base física SQLite (gastos.db) tiene una sola tabla de negocio:
 * movimientos. TIPO y CATEGORIA son entidades conceptuales/catálogo en
 * código (Calculos), no tablas físicas ni llaves foráneas: en movimientos
 * se guardan desnormalizadas como tipo INTEGER (0 egreso, 1 ingreso) y
 * categoria TEXT. El diagrama lo dice explícitamente para no inventar
 * relaciones físicas que SQLite no impone.
 */
public final class EsquemaBd {
  private EsquemaBd(){}

  public static final String BASE_DATOS="gastos.db";
  public static final String TABLA_FISICA="movimientos";
  public static final String TABLA_INTERNA="sqlite_sequence";

  public static final String[] CAMPOS_MOVIMIENTOS={
    "id","tipo","monto","categoria","nota","fecha"
  };
  public static final String[] TIPOS_MOVIMIENTOS={
    "INTEGER","INTEGER","INTEGER","TEXT","TEXT","TEXT"
  };
  public static final String[] DETALLE_MOVIMIENTOS={
    "PK · AUTOINCREMENT",
    "0 = egreso · 1 = ingreso",
    "centavos enteros (long)",
    "nombre de categoría",
    "texto opcional",
    "ISO AAAA-MM-DD"
  };

  public static final String[] ENTIDADES={"TIPO","CATEGORIA","MOVIMIENTO"};
  public static final String[] RELACIONES={
    "TIPO 1 ─── N CATEGORIA",
    "TIPO 1 ─── N MOVIMIENTO",
    "CATEGORIA 1 ─── N MOVIMIENTO"
  };
  public static final String[] RELACIONES_DETALLE={
    "cada categoría pertenece a un tipo (catálogo en código)",
    "movimientos.tipo guarda 0/1 (sin FK física)",
    "movimientos.categoria guarda el nombre (sin FK física)"
  };

  /** true si el campo es la llave primaria física de movimientos. */
  public static boolean esPk(String campo){ return "id".equals(campo); }

  /** Descripción segura: esquema y cardinalidades, nunca valores de filas. */
  public static String descripcionAccesible(){
    return "Diagrama EER de "+BASE_DATOS+". Tabla física "+TABLA_FISICA+
      " con campos id, tipo, monto, categoria, nota y fecha. "+
      "Relaciones conceptuales: un tipo tiene muchas categorías, "+
      "un tipo tiene muchos movimientos y una categoría tiene muchos "+
      "movimientos. Tipo y categoría son catálogos en código, no tablas "+
      "físicas ni llaves foráneas.";
  }

  /** Compara los campos leídos con PRAGMA table_info contra el modelo. */
  public static boolean camposCoinciden(String[] leidos){
    if(leidos==null||leidos.length!=CAMPOS_MOVIMIENTOS.length) return false;
    for(int i=0;i<CAMPOS_MOVIMIENTOS.length;i++)
      if(!CAMPOS_MOVIMIENTOS[i].equals(leidos[i])) return false;
    return true;
  }
}
