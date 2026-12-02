# Fuentes y lectura — 29/11/2026

reviews.csv contiene 20 observaciones manualmente seleccionadas. Los enlaces de colecciones se localizan por autor y fecha, no por una URL individual inventada. Se usan extractos mínimos y se conserva el contexto en una columna separada. No se redistribuyen reseñas completas.

| Fuente | Página | Registros |
| --- | --- | --- |
| Capterra, Loyverse | https://www.capterra.com/p/150632/Loyverse-POS/reviews/ | R01–R05 |
| Capterra, Square | https://www.capterra.com/p/275802/Square-Point-of-Sale/reviews/ | R06–R10 |
| Google Play, Loyverse | https://play.google.com/store/apps/details?hl=en_US&id=com.loyverse.sale | R11–R13 |
| App Store, Loyverse | https://apps.apple.com/us/app/loyverse-pos-point-of-sale/id1070865387?platform=ipad&see-all=reviews | R14–R17 |
| Reddit, necesidades de comercio nuevo | https://www.reddit.com/r/smallbusiness/comments/1q5i48a/need_help_choosing_pos_inventory_and_book_keeping/ | R18 |
| Reddit, operación local sencilla | https://www.reddit.com/r/POS/comments/1ofbyld/need_offline_pos_machine_for_small_store/ | R19 |
| Reddit, segunda mano | https://www.reddit.com/r/smallbusiness/comments/1aq4wd1/pos_system_for_small_second_hand_store/ | R20 |

Documentación de contraste, excluida de las 20 observaciones:

- https://help.loyverse.com/help/offline-work-of-pos
- https://help.loyverse.com/help/how-issue-refund-loyverse-pos

No se contaron totales de reseñas anunciados por las plataformas como si se hubieran leído. No se añadieron testimonios promocionales de agregadores. GetApp/uniCenta no proporcionó texto de reseña aprovechable en la página abierta. No se consideraron reseñas de Odoo sin comprobar que fueran del caso POS.

## Reproducción

Desde la raíz del proyecto, Python 3:

```powershell
python C:\Users\danil\.codex\skills\replica-entrepreneur\reviews.py replica/reviews.csv --themes replica/themes-pos.json --today 2026-11-29 --out replica/feedback-regenerated.md
```

La versión feedback.md añade una advertencia en español a la salida automática. El script no consulta Internet: reorganiza solo la evidencia recogida. theme-counts.csv registra recuentos, plataformas, evidencia débil y puntuación. No es un pronóstico de mercado.

features.csv usa el esquema de Replica. original=no es una convención de propuesta para nuestro producto propio, no una afirmación de que ningún competidor tenga esa función. clone=no indica que la mejora o su validación está pendiente, aunque el componente base ya exista. No ejecutar un puntaje de paridad de clon sobre estas propuestas.
