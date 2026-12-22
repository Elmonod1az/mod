# Habilidades RPG (Minecraft 1.16.5, Fabric) — v0.2.0

## Estado v0.2.0
- Menú con K (o botón en el inventario): 4 secciones, 6 categorías, botones -/+ (Mayús = 10).
- XP jugando en 19 habilidades (falta Alquimia). Bonos en 14; faltan Ganadería, Pesca, Fabricación, Alquimia, Encantamiento y Exploración.
- Probado solo el núcleo Java. Interfaz, red, mixins y eventos aún sin compilar.
- Límites: un bloque colocado y movido por pistón puede volver a dar XP; las granjas de monstruos no se filtran; sin historial de niveles.

## Compilar
- GitHub: sube el contenido de esta carpeta (incluida `.github`) a un repositorio; pestaña Actions > build > descarga `mod-jar`.
- PC: JDK 17 y Gradle 8.8, luego `gradle build`. JAR en `build/libs/` (usa el que NO termina en `-sources`).

Instalar junto con Fabric Loader y Fabric API 0.42.0+1.16.

## Probar (con trucos activados para `xp`)
    K                             abrir el menú
    /rpg                          ver progreso en el chat
    /rpg xp mineria 1000          dar XP (operador)
    /rpg sumar tala 2             asignar puntos
    /rpg restar tala 1            recuperar
    /rpg reiniciar                recuperar todos

Config: `config/habilidadesrpg.properties` (se crea sola; reiniciar tras editar).
