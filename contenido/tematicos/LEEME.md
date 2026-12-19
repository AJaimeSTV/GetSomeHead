# Cabezarios temáticos

Aquí están los cabezarios temáticos de la app (Navidad, etc.). **Se pueden editar desde la web de GitHub
sin sacar versión nueva**: la app descarga estos archivos al abrirse (tarda unos minutos en notarse) y
guarda la última copia para cuando no hay internet. La APK lleva además una copia de seguridad.

## Cambiar las palabras de un temático

Abre su archivo (por ejemplo `navidad.txt`), pulsa el lápiz ✏️, cambia las palabras (**una por línea**)
y pulsa *Commit changes*. Las líneas vacías, las repetidas y las que empiezan por `#` se ignoran.

## Poner el tier de cada palabra

En los temáticos los tiers no salen de la frecuencia de uso: **los pones tú a mano**. Detrás de la
palabra escribe una barra `|` y el tier:

```
turrón | legendario
villancico | 2
cuñado | Épica
belén
```

- Vale el nombre normal del tier (Común, Poco común, Rara, Épica, Mítico, Legendario, CR7 EL BICHO),
  el nombre propio del temático (ver abajo) o un número del 1 (Común) al 7 (CR7 EL BICHO).
  Da igual mayúsculas o tildes.
- Una palabra sin tier se muestra sin tier.
- El color sigue siendo el de siempre: 1 gris (sin borde), 2 verde, 3 azul, 4 morado, 5 naranja, 6 rosa, 7 dorado.

## Nombres propios de los tiers de un temático

En su bloque de `catalogo.json` añade `"tiers"` con los 7 nombres, del más común al más raro:

```json
    "tiers": ["Polvorón", "Mantecado", "Turrón blando", "Turrón duro", "Mazapán", "Roscón", "CR7 EL BICHO"]
```

Si no pones `"tiers"`, se usan los nombres normales. En la tarjeta del temático solo sale el nombre del
tier (no el percentil ni la frecuencia, que solo tienen sentido en la General).

## Añadir un temático nuevo

1. Crea un archivo nuevo en esta carpeta, por ejemplo `verano.txt`, con una palabra por línea.
2. En `catalogo.json` añade un bloque como el de Navidad (separado por una coma):

```json
  {
    "id": "verano",
    "nombre": "Verano",
    "descripcion": "Chanclas, sombrillas y paella",
    "archivo": "verano.txt",
    "de_pago": false
  }
```

- `id`: nombre interno, sin espacios ni tildes. No lo cambies una vez publicado.
- `nombre`: lo que se ve en la app.
- `tiers`: opcional, los 7 nombres propios de los tiers.
- `de_pago`, `producto`, `tema`: preparados para el futuro (pago y aspecto visual). Hoy todos son gratis.

Para quitar un temático, borra su bloque de `catalogo.json`.
