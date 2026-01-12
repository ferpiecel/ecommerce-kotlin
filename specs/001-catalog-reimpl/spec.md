# Especificación de Feature: Reimplementación del Contexto de Catálogo

**Feature Branch**: `001-catalog-reimpl`
**Creado**: 2025-12-19
**Estado**: Borrador
**Entrada**: Reimplementar el contexto de catálogo (catalog) del proyecto ShopNow siguiendo estrictamente el PRD.md

## User Scenarios & Testing *(obligatorio)*

### User Story 1 - Gestión Completa de Productos (Prioridad: P1)

Como administrador del catálogo, necesito crear, actualizar, consultar y eliminar productos con toda su información (SKU, nombre, descripción, precio, inventario, estado), para mantener el catálogo actualizado y permitir que los clientes puedan ver y comprar productos.

**Por qué esta prioridad**: Es la funcionalidad core del contexto de catálogo. Sin productos, no hay e-commerce. Esta historia entrega valor inmediato permitiendo gestionar el inventario básico.

**Test independiente**: Se puede probar completamente creando un producto nuevo, verificando que se persiste correctamente, actualizándolo, consultándolo por ID, y eliminándolo (soft delete). Entrega valor porque permite tener productos en el sistema listos para venta.

**Escenarios de Aceptación**:

1. **Dado** que soy un administrador del catálogo, **Cuando** creo un producto con SKU único, nombre, descripción, precio válido (mayor a 0), stock inicial y categoría, **Entonces** el sistema crea el producto en estado DRAFT y genera un ID único y slug automático
2. **Dado** que existe un producto en estado DRAFT, **Cuando** lo activo, **Entonces** el producto cambia a estado ACTIVE y se registra un evento ProductActivated
3. **Dado** que existe un producto activo, **Cuando** actualizo su precio, **Entonces** el sistema actualiza el precio y registra un evento ProductPriceChanged con el precio anterior y el nuevo
4. **Dado** que existe un producto, **Cuando** consulto por su ID, **Entonces** el sistema retorna toda la información del producto incluyendo precio, stock, estado y categoría
5. **Dado** que existe un producto activo, **Cuando** lo desactivo, **Entonces** el producto cambia a estado INACTIVE y ya no aparece en búsquedas públicas
6. **Dado** que existe un producto, **Cuando** lo elimino, **Entonces** el sistema lo marca como DELETED (soft delete) y ya no es accesible

---

### User Story 2 - Gestión de Inventario con Reservas (Prioridad: P1)

Como sistema de gestión de pedidos, necesito reservar y liberar stock de productos de forma atómica, para garantizar que no se vendan más unidades de las disponibles y mantener consistencia de inventario.

**Por qué esta prioridad**: Es crítico para la integridad del negocio. Sin gestión de inventario, se pueden vender productos sin stock, causando problemas operacionales graves. Esta funcionalidad permite integración con el contexto de Orders.

**Test independiente**: Se puede probar creando un producto con stock inicial de 100 unidades, reservando 30 unidades (stock queda en 70), intentando reservar 80 unidades (debe fallar por stock insuficiente), y liberando las 30 unidades reservadas (stock vuelve a 100). Entrega valor porque previene sobreventa.

**Escenarios de Aceptación**:

1. **Dado** que un producto tiene stock disponible de 100 unidades, **Cuando** reservo 30 unidades, **Entonces** el stock disminuye a 70 y se registra un evento StockReserved
2. **Dado** que un producto tiene 70 unidades disponibles, **Cuando** intento reservar 80 unidades, **Entonces** el sistema lanza una excepción InsufficientStockException
3. **Dado** que tengo 30 unidades reservadas, **Cuando** libero esas 30 unidades, **Entonces** el stock aumenta a 100 y se registra un evento StockReleased
4. **Dado** que un producto tiene 0 unidades en stock, **Cuando** se consulta el producto, **Entonces** el sistema registra un evento ProductOutOfStockEvent
5. **Dado** que un producto tiene 5 unidades (por debajo del umbral de 10), **Cuando** se consulta el stock, **Entonces** el sistema registra un evento ProductStockLowEvent

---

### User Story 3 - Búsqueda Básica de Productos (Prioridad: P1)

Como cliente de la tienda, necesito buscar productos por nombre, SKU o descripción, y filtrar por categoría y estado, para encontrar rápidamente los productos que quiero comprar.

**Por qué esta prioridad**: Sin capacidad de búsqueda, los clientes no pueden encontrar productos. Es esencial para la experiencia de usuario básica del e-commerce.

**Test independiente**: Se puede probar creando varios productos, buscando por palabra clave (ej: "laptop"), filtrando por categoría específica, y verificando paginación. Entrega valor porque permite a los clientes descubrir productos.

**Escenarios de Aceptación**:

1. **Dado** que existen 50 productos en el catálogo, **Cuando** busco productos sin filtros con paginación (página 0, tamaño 20), **Entonces** el sistema retorna los primeros 20 productos ordenados por fecha de creación descendente
2. **Dado** que existen productos con nombres "Laptop Dell", "Laptop HP", "Mouse Logitech", **Cuando** busco por la palabra "laptop", **Entonces** el sistema retorna solo los productos que contienen "laptop" en nombre o descripción (case-insensitive)
3. **Dado** que existen productos en categoría "Electrónica" y "Ropa", **Cuando** filtro por categoría "Electrónica", **Entonces** el sistema retorna solo productos de esa categoría
4. **Dado** que existen productos en estado ACTIVE, INACTIVE y DRAFT, **Cuando** consulto como cliente (sin privilegios admin), **Entonces** el sistema retorna solo productos en estado ACTIVE
5. **Dado** que existen 100 productos, **Cuando** consulto productos destacados (featured = true), **Entonces** el sistema retorna solo los productos marcados como destacados

---

### User Story 4 - Gestión de Categorías con Estructura Jerárquica (Prioridad: P2)

Como administrador del catálogo, necesito crear categorías organizadas en árbol (categorías padre e hijas), para estructurar lógicamente el catálogo y facilitar la navegación de los clientes.

**Por qué esta prioridad**: Mejora significativamente la experiencia de navegación y la organización del catálogo. No es crítico para MVP (los productos pueden existir sin categorías organizadas jerárquicamente), pero es muy importante para escalar el catálogo.

**Test independiente**: Se puede probar creando una categoría raíz "Electrónica", luego categorías hijas "Computadoras" y "Accesorios", y una nieta "Laptops" (hija de Computadoras). Verificar navegación del árbol completo. Entrega valor porque permite organizar catálogos grandes.

**Escenarios de Aceptación**:

1. **Dado** que soy administrador, **Cuando** creo una categoría raíz sin parent_id, **Entonces** el sistema crea la categoría con nivel 0 en la jerarquía
2. **Dado** que existe una categoría "Electrónica", **Cuando** creo una categoría "Computadoras" con parent_id = "Electrónica", **Entonces** el sistema crea la categoría hija con nivel 1
3. **Dado** que existe una jerarquía Electrónica > Computadoras > Laptops, **Cuando** consulto la ruta (path) de "Laptops", **Entonces** el sistema retorna ["Electrónica", "Computadoras", "Laptops"]
4. **Dado** que existe una categoría "Electrónica" con 5 subcategorías, **Cuando** consulto todas las categorías descendientes, **Entonces** el sistema retorna las 5 subcategorías y todas sus hijas recursivamente
5. **Dado** que una categoría "Computadoras" tiene 20 productos asignados, **Cuando** intento eliminarla, **Entonces** el sistema rechaza la operación y sugiere reasignar productos primero

---

### User Story 5 - Asignación de Productos a Categorías (Prioridad: P2)

Como administrador del catálogo, necesito asignar productos a categorías específicas y cambiar esas asignaciones, para organizar el catálogo y permitir navegación por categoría.

**Por qué esta prioridad**: Complementa la gestión de categorías y permite aprovechar la estructura jerárquica. Es importante pero no crítico para el MVP inicial.

**Test independiente**: Se puede probar asignando un producto "Laptop Dell" a categoría "Laptops", luego reasignándolo a "Computadoras", y verificando que las consultas por categoría reflejan los cambios. Entrega valor porque permite organizar productos lógicamente.

**Escenarios de Aceptación**:

1. **Dado** que existe un producto sin categoría asignada, **Cuando** lo asigno a la categoría "Laptops", **Entonces** el sistema actualiza el product.categoryId y registra un evento ProductAssignedToCategoryEvent
2. **Dado** que un producto está en categoría "Computadoras", **Cuando** lo reasigno a "Laptops", **Entonces** el sistema actualiza la categoría y registra el evento correspondiente
3. **Dado** que existen 10 productos en categoría "Laptops", **Cuando** consulto productos de esa categoría, **Entonces** el sistema retorna los 10 productos
4. **Dado** que una categoría "Electrónica" tiene subcategorías "Computadoras" y "Laptops", **Cuando** consulto productos de "Electrónica" incluyendo subcategorías, **Entonces** el sistema retorna productos de "Electrónica", "Computadoras" y "Laptops"

---

### User Story 6 - Búsqueda Avanzada con Full-Text Search (Prioridad: P2)

Como cliente de la tienda, necesito buscar productos usando búsqueda de texto completo con relevancia, para encontrar productos incluso con búsquedas imprecisas o parciales.

**Por qué esta prioridad**: Mejora significativamente la experiencia de búsqueda comparado con búsqueda básica. Es importante para catálogos grandes, pero no crítico para MVP.

**Test independiente**: Se puede probar buscando "laptop gamer" y verificando que encuentra "Laptop Gaming Dell G15" con alta relevancia, incluso con errores de tipeo como "laptpo gamer". Entrega valor mejorando tasa de conversión de búsquedas.

**Escenarios de Aceptación**:

1. **Dado** que existen productos con nombres "Laptop Gaming Dell", "Mouse Gamer Logitech", "Laptop HP Business", **Cuando** busco "laptop gamer", **Entonces** el sistema retorna primero "Laptop Gaming Dell" (mayor relevancia) y luego "Laptop HP Business"
2. **Dado** que existe un producto "Laptop Dell XPS 13", **Cuando** busco "laptpo dell" (con error de tipeo), **Entonces** el sistema usa fuzzy search y retorna "Laptop Dell XPS 13"
3. **Dado** que un producto tiene descripción "Computadora portátil de alto rendimiento", **Cuando** busco "alto rendimiento", **Entonces** el sistema encuentra el producto buscando en el campo descripción
4. **Dado** que existen productos con precios variados, **Cuando** busco "laptop" y filtro por rango de precio 500-1000, **Entonces** el sistema retorna solo productos en ese rango
5. **Dado** que busco productos, **Cuando** ordeno por relevancia, **Entonces** los productos con más coincidencias en nombre aparecen primero que los que solo coinciden en descripción

---

### User Story 7 - Gestión de Imágenes de Producto (Prioridad: P3)

Como administrador del catálogo, necesito agregar múltiples imágenes a cada producto con orden de visualización, para que los clientes puedan ver el producto desde diferentes ángulos.

**Por qué esta prioridad**: Mejora la presentación visual de productos, pero no es crítico para funcionalidad básica. Se puede lanzar MVP con una imagen por producto o placeholders.

**Test independiente**: Se puede probar agregando 5 imágenes a un producto con display_order (1, 2, 3, 4, 5), reordenándolas, eliminando una, y verificando que la primera imagen se usa como thumbnail. Entrega valor mejorando conversión de ventas.

**Escenarios de Aceptación**:

1. **Dado** que existe un producto, **Cuando** agrego una imagen con URL válida y display_order = 1, **Entonces** el sistema crea la imagen asociada al producto y registra un evento ProductImageAdded
2. **Dado** que un producto tiene 3 imágenes, **Cuando** agrego una cuarta imagen, **Entonces** el sistema valida que la URL sea accesible y el formato sea imagen válido (JPEG, PNG, WebP)
3. **Dado** que un producto tiene imágenes con display_order [1, 2, 3], **Cuando** consulto las imágenes del producto, **Entonces** el sistema las retorna ordenadas por display_order ascendente
4. **Dado** que un producto tiene 5 imágenes, **Cuando** elimino la imagen con display_order = 2, **Entonces** el sistema elimina la imagen y los display_order restantes se mantienen (no se reordenan automáticamente)
5. **Dado** que un producto tiene imágenes, **Cuando** cambio el display_order de la imagen 3 a 1, **Entonces** esa imagen se convierte en la imagen principal (thumbnail)

---

### User Story 8 - Gestión de Productos Destacados (Prioridad: P3)

Como administrador del catálogo, necesito marcar productos como "destacados" para promoverlos en la página principal y aumentar su visibilidad.

**Por qué esta prioridad**: Es una funcionalidad de marketing útil pero no esencial para el MVP. Se puede agregar después del lanzamiento inicial.

**Test independiente**: Se puede probar marcando 10 productos como featured, consultando productos destacados, y verificando que aparecen en consultas específicas. Entrega valor permitiendo promociones dirigidas.

**Escenarios de Aceptación**:

1. **Dado** que existe un producto en estado ACTIVE, **Cuando** lo marco como destacado (featured = true), **Entonces** el sistema actualiza el flag y el producto aparece en consultas de productos destacados
2. **Dado** que existen 100 productos y 10 están marcados como destacados, **Cuando** consulto productos destacados, **Entonces** el sistema retorna solo los 10 productos destacados
3. **Dado** que un producto destacado pasa a estado INACTIVE, **Cuando** consulto productos destacados, **Entonces** ese producto no aparece en los resultados (solo productos ACTIVE y featured)
4. **Dado** que existen productos destacados en múltiples categorías, **Cuando** consulto productos destacados de categoría "Electrónica", **Entonces** el sistema retorna solo productos destacados de esa categoría

---

### User Story 9 - Filtros Avanzados y Ordenamiento (Prioridad: P3)

Como cliente de la tienda, necesito filtrar productos por múltiples criterios (precio, stock disponible, fecha de creación) y ordenar resultados, para refinar búsquedas y encontrar exactamente lo que busco.

**Por qué esta prioridad**: Mejora la experiencia de usuario para catálogos grandes, pero no es esencial para MVP. Los clientes pueden navegar sin filtros avanzados inicialmente.

**Test independiente**: Se puede probar aplicando filtros combinados (categoría = "Laptops" AND precio 500-1500 AND stock > 0), ordenando por precio ascendente, y verificando paginación. Entrega valor reduciendo tiempo de búsqueda.

**Escenarios de Aceptación**:

1. **Dado** que existen productos con precios variados, **Cuando** filtro por precio mínimo 500 y máximo 1500, **Entonces** el sistema retorna solo productos en ese rango
2. **Dado** que existen productos con stock 0 y stock > 0, **Cuando** filtro solo productos disponibles (stock > 0), **Entonces** el sistema retorna solo productos con inventario
3. **Dado** que existen productos, **Cuando** ordeno por precio ascendente, **Entonces** el sistema retorna productos del más barato al más caro
4. **Dado** que existen productos, **Cuando** ordeno por fecha de creación descendente, **Entonces** el sistema retorna productos más recientes primero
5. **Dado** que aplico filtros de categoría "Electrónica", precio 500-1000, stock > 0, **Cuando** ordeno por precio descendente, **Entonces** el sistema aplica todos los filtros y ordenamiento correctamente

---

### Edge Cases

- ¿Qué sucede cuando intento crear un producto con un SKU que ya existe? El sistema debe rechazar la operación con un error BusinessRuleViolationException indicando que el SKU debe ser único.
- ¿Qué sucede cuando intento reservar stock de un producto que está en estado DELETED? El sistema debe rechazar la operación con un error indicando que no se puede operar sobre productos eliminados.
- ¿Qué sucede cuando intento crear una categoría con un parent_id que no existe? El sistema debe validar la existencia de la categoría padre y rechazar con un error EntityNotFoundException.
- ¿Qué sucede cuando intento eliminar una categoría que tiene subcategorías? El sistema debe rechazar la operación y sugerir eliminar primero las subcategorías o reasignarlas.
- ¿Qué sucede cuando actualizo el precio de un producto a un valor negativo? El sistema debe validar que el precio sea mayor a 0 y rechazar con IllegalArgumentException.
- ¿Qué sucede cuando agrego una imagen con URL inválida o inaccesible? El sistema debe validar la URL y rechazar con un error de validación.
- ¿Qué sucede si dos requests intentan reservar el mismo stock simultáneamente? El sistema debe usar optimistic locking o transacciones para garantizar que solo una reserva se procesa correctamente.
- ¿Qué sucede cuando busco productos con paginación más allá de las páginas disponibles (ej: página 1000)? El sistema debe retornar un arreglo vacío sin error.
- ¿Qué sucede cuando intento activar un producto que no tiene precio configurado? El sistema debe validar que el producto tenga precio válido antes de activar.
- ¿Qué sucede cuando una categoría tiene un ciclo en su jerarquía (A → B → C → A)? El sistema debe detectar y prevenir ciclos en la jerarquía de categorías.

## Requirements *(obligatorio)*

### Functional Requirements

#### Gestión de Productos (Product Management)

- **FR-001**: El sistema DEBE permitir crear productos con SKU único, nombre, descripción, precio (con moneda), stock inicial, categoría, y generar automáticamente un slug único basado en el nombre
- **FR-002**: El sistema DEBE validar que el SKU sea único en todo el catálogo antes de crear o actualizar un producto
- **FR-003**: El sistema DEBE validar que el precio sea mayor a 0 y tenga una moneda válida (código ISO 4217 de 3 caracteres)
- **FR-004**: El sistema DEBE crear productos en estado DRAFT por defecto, requiriendo activación explícita para que sean visibles públicamente
- **FR-005**: El sistema DEBE permitir actualizar nombre, descripción, precio, stock, categoría y estado de productos existentes
- **FR-006**: El sistema DEBE registrar eventos de dominio para: ProductCreated, ProductPriceChanged, ProductActivated, ProductDeactivated
- **FR-007**: El sistema DEBE implementar soft delete (estado DELETED) en lugar de eliminación física de productos
- **FR-008**: El sistema DEBE permitir consultar productos por ID, retornando toda la información del producto
- **FR-009**: El sistema DEBE permitir listar todos los productos con paginación (página y tamaño configurables)
- **FR-010**: El sistema DEBE validar que un producto tenga precio válido (> 0) antes de permitir su activación

#### Gestión de Inventario (Inventory Management)

- **FR-011**: El sistema DEBE permitir reservar stock de un producto, disminuyendo el stock disponible de forma atómica
- **FR-012**: El sistema DEBE lanzar InsufficientStockException cuando se intente reservar más stock del disponible
- **FR-013**: El sistema DEBE permitir liberar stock previamente reservado, incrementando el stock disponible
- **FR-014**: El sistema DEBE registrar eventos StockReservedEvent y StockReleasedEvent con la cantidad y reservation_id
- **FR-015**: El sistema DEBE registrar ProductOutOfStockEvent cuando el stock llegue a 0
- **FR-016**: El sistema DEBE registrar ProductStockLowEvent cuando el stock caiga por debajo de un umbral configurable (default: 10 unidades)
- **FR-017**: El sistema DEBE garantizar consistencia de stock usando transacciones o optimistic locking para operaciones concurrentes

#### Búsqueda y Filtrado (Search & Filtering)

- **FR-018**: El sistema DEBE permitir buscar productos por palabra clave (buscando en nombre, descripción y SKU) de forma case-insensitive
- **FR-019**: El sistema DEBE permitir filtrar productos por categoría (category_id)
- **FR-020**: El sistema DEBE permitir filtrar productos por estado (ACTIVE, INACTIVE, DRAFT, DELETED)
- **FR-021**: El sistema DEBE retornar solo productos ACTIVE en búsquedas públicas (sin autenticación admin)
- **FR-022**: El sistema DEBE soportar paginación en todas las consultas de productos (página, tamaño)
- **FR-023**: El sistema DEBE ordenar resultados de búsqueda por fecha de creación descendente por defecto
- **FR-025**: El sistema DEBE implementar full-text search usando PostgreSQL GIN indexes y búsqueda por vector (tsvector)
- **FR-026**: El sistema DEBE soportar fuzzy search para tolerar errores de tipeo en búsquedas
- **FR-027**: El sistema DEBE ordenar resultados de búsqueda por relevancia (coincidencias en nombre > descripción > SKU)
- **FR-028**: El sistema DEBE permitir filtrar productos por rango de precio (precio_min, precio_max)
- **FR-029**: El sistema DEBE permitir filtrar productos por disponibilidad de stock (stock > 0)
- **FR-030**: El sistema DEBE permitir ordenar productos por precio (ascendente/descendente) y fecha de creación (ascendente/descendente)

#### Gestión de Categorías (Category Management)

- **FR-031**: El sistema DEBE permitir crear categorías con nombre, descripción y parent_id opcional
- **FR-032**: El sistema DEBE soportar jerarquía de categorías ilimitada (árbol de profundidad N)
- **FR-033**: El sistema DEBE validar que el parent_id exista antes de crear una categoría hija
- **FR-034**: El sistema DEBE detectar y prevenir ciclos en la jerarquía de categorías (A → B → C → A) usando recursive CTE o validación en CategoryTreeService.validateNoCycle()
- **FR-035**: El sistema DEBE calcular el nivel (depth) de una categoría en la jerarquía automáticamente
- **FR-036**: El sistema DEBE permitir consultar la ruta completa (path) de una categoría desde la raíz hasta la categoría actual
- **FR-037**: El sistema DEBE permitir consultar todas las categorías descendientes (subcategorías recursivas) de una categoría
- **FR-038**: El sistema DEBE impedir eliminar una categoría que tenga productos asignados, sugiriendo reasignar productos primero
- **FR-039**: El sistema DEBE impedir eliminar una categoría que tenga subcategorías, sugiriendo eliminar subcategorías primero
- **FR-040**: El sistema DEBE registrar CategoryCreatedEvent cuando se crea una categoría
- **FR-041**: El sistema DEBE permitir actualizar nombre y descripción de categorías existentes
- **FR-042**: El sistema DEBE generar slug único para cada categoría basado en su nombre

#### Asignación de Productos a Categorías

- **FR-043**: El sistema DEBE permitir asignar un producto a una categoría específica (actualizar product.categoryId)
- **FR-044**: El sistema DEBE registrar ProductAssignedToCategoryEvent cuando se asigna o reasigna una categoría
- **FR-045**: El sistema DEBE permitir consultar todos los productos de una categoría específica
- **FR-046**: El sistema DEBE permitir consultar productos de una categoría incluyendo todas sus subcategorías (búsqueda recursiva)

#### Gestión de Imágenes de Producto (Product Images)

- **FR-047**: El sistema DEBE permitir agregar múltiples imágenes a un producto con URL de imagen y display_order
- **FR-048**: El sistema DEBE validar que la URL de imagen tenga formato válido (URL pattern validation). Validación HTTP opcional por performance (puede delegarse a frontend o CDN)
- **FR-049**: El sistema DEBE validar que el formato de imagen sea compatible (JPEG, PNG, WebP, GIF)
- **FR-050**: El sistema DEBE permitir ordenar imágenes por display_order (menor = primera imagen / thumbnail)
- **FR-051**: El sistema DEBE permitir eliminar imágenes de un producto
- **FR-052**: El sistema DEBE permitir actualizar el display_order de imágenes existentes
- **FR-053**: El sistema DEBE registrar ProductImageAddedEvent cuando se agrega una imagen
- **FR-054**: El sistema DEBE retornar las imágenes de un producto ordenadas por display_order ascendente

#### Productos Destacados (Featured Products)

- **FR-055**: El sistema DEBE permitir marcar productos como destacados (featured = true)
- **FR-056**: El sistema DEBE permitir desmarcar productos destacados (featured = false)
- **FR-057**: El sistema DEBE permitir consultar solo productos destacados
- **FR-058**: El sistema DEBE retornar solo productos ACTIVE en consultas de productos destacados (excluir INACTIVE, DRAFT, DELETED)

#### Arquitectura y Calidad (Architecture & Quality)

- **FR-059**: El sistema DEBE implementar todos los componentes usando Hexagonal Architecture (domain, application, infrastructure layers)
- **FR-060**: El sistema DEBE mantener el domain layer libre de dependencias de frameworks (Spring, R2DBC, etc.)
- **FR-061**: El sistema DEBE implementar todos los repositorios usando R2DBC para operaciones reactivas (suspend fun, Flow)
- **FR-062**: El sistema DEBE exponer todos los endpoints REST usando Spring WebFlux (reactive)
- **FR-063**: El sistema DEBE implementar todas las migraciones de base de datos usando Flyway
- **FR-064**: El sistema DEBE usar el schema catalog.* para todas las tablas del contexto
- **FR-065**: El sistema NO DEBE crear foreign keys a otros schemas (aislamiento de bounded context)
- **FR-066**: El sistema DEBE comunicarse con otros contextos exclusivamente mediante domain events
- **FR-067**: El sistema DEBE implementar tests en los 3 layers: domain (Kotest), application (MockK), infrastructure (Testcontainers)
- **FR-068**: El sistema DEBE usar Value Objects para: SKU, Slug, Money, ProductStatus, StockQuantity, ImageUrl
- **FR-069**: El sistema DEBE usar Aggregates para: Product, Category
- **FR-070**: El sistema DEBE implementar factory methods en aggregates en lugar de constructores públicos
- **FR-071**: El sistema DEBE implementar behavior-rich domain models (no anemic models)

### Key Entities

#### Product (Aggregate Root)
Representa un producto en el catálogo de la tienda. Contiene: ID único, SKU (código único), nombre, descripción, precio (Money value object), stock disponible, estado (ProductStatus), categoría asociada (category_id sin FK), slug único para URLs, flag de destacado (featured). Comportamientos: crear producto, cambiar precio, reservar/liberar stock, activar/desactivar, marcar como destacado. Registra eventos: ProductCreated, ProductPriceChanged, StockReserved, StockReleased, ProductActivated, ProductDeactivated, ProductOutOfStock, ProductStockLow.

#### Category (Aggregate Root)
Representa una categoría de productos con soporte para jerarquía de árbol. Contiene: ID único, nombre, descripción, parent_id (para jerarquía), nivel en el árbol (depth), slug único. Comportamientos: crear categoría, actualizar información, validar ciclos en jerarquía, calcular ruta (path), obtener descendientes. Registra eventos: CategoryCreated, CategoryUpdated.

#### ProductImage (Entity)
Representa una imagen asociada a un producto. Contiene: ID único, product_id (dueño), URL de la imagen (ImageUrl value object), display_order (para ordenamiento). No es aggregate root, pertenece al aggregate Product. Comportamientos: validar URL, cambiar orden de visualización.

#### SKU (Value Object)
Código único de producto (Stock Keeping Unit). Auto-validación: debe tener formato específico (ej: 8-20 caracteres alfanuméricos), debe ser único en el catálogo. Inmutable.

#### Slug (Value Object)
Identificador URL-friendly generado a partir del nombre del producto o categoría. Auto-validación: solo letras minúsculas, números y guiones, debe ser único. Auto-generación a partir del nombre. Inmutable.

#### Money (Value Object - Shared Kernel)
Representa un monto monetario con su moneda. Contiene: amount (BigDecimal), currency (código ISO 4217). Validaciones: amount >= 0, currency debe ser código de 3 letras. Operaciones: add, subtract, multiply. Inmutable.

#### ProductStatus (Enum/Value Object)
Estados posibles de un producto: DRAFT (creado pero no visible), ACTIVE (visible y disponible), INACTIVE (temporalmente oculto), DELETED (eliminado - soft delete). Define transiciones válidas entre estados.

#### StockQuantity (Value Object)
Representa cantidad de inventario. Validación: debe ser >= 0. Comportamientos: verificar disponibilidad, comparar con umbral de stock bajo.

#### ImageUrl (Value Object)
URL de una imagen de producto. Auto-validación: debe ser URL válida, debe apuntar a recurso de imagen (validar content-type o extensión), debe ser accesible (HTTP 200). Inmutable.

## Success Criteria *(obligatorio)*

### Measurable Outcomes

#### Funcionalidad Core

- **SC-001**: Los administradores pueden crear un producto completo (con todos los campos requeridos) en menos de 30 segundos
- **SC-002**: El sistema procesa operaciones de reserva de stock en menos de 100ms (percentil 95)
- **SC-003**: Los clientes pueden buscar y encontrar productos relevantes en menos de 1 segundo (búsqueda básica)
- **SC-004**: El sistema previene el 100% de casos de sobreventa (stock negativo) mediante validación atómica de inventario
- **SC-005**: El sistema mantiene consistencia de inventario en escenarios de concurrencia con al menos 1000 reservas simultáneas

#### Escalabilidad y Performance

- **SC-006**: El sistema soporta un catálogo de al menos 100,000 productos sin degradación de performance en búsquedas
- **SC-007**: Las consultas de productos con paginación retornan resultados en menos de 200ms (percentil 95)
- **SC-008**: El full-text search procesa búsquedas complejas (múltiples palabras, fuzzy search) en menos de 500ms (percentil 95)
- **SC-009**: El sistema soporta al menos 10,000 consultas concurrentes de productos sin degradación significativa (< 10% aumento en latencia)

#### Calidad de Búsqueda

- **SC-010**: Al menos el 90% de búsquedas por nombre de producto retornan el producto esperado en los primeros 5 resultados
- **SC-011**: El fuzzy search tolera hasta 2 errores de tipeo y sigue retornando resultados relevantes en al menos el 80% de los casos
- **SC-012**: Los clientes encuentran productos usando solo palabras clave parciales en al menos el 85% de intentos de búsqueda

#### Experiencia de Usuario

- **SC-013**: Los clientes pueden navegar por la jerarquía de categorías completa (hasta nivel 5) en menos de 2 segundos por nivel
- **SC-014**: Los administradores pueden reorganizar categorías (cambiar parent_id) sin tiempo de inactividad del sistema
- **SC-015**: Las imágenes de productos se cargan y muestran correctamente en al menos el 99% de los casos

#### Arquitectura y Mantenibilidad

- **SC-016**: El 100% del código del domain layer está libre de dependencias de frameworks (verificable mediante análisis estático de dependencias)
- **SC-017**: Todos los casos de uso críticos (crear producto, reservar stock, buscar productos) tienen cobertura de tests de al menos 90%
- **SC-018**: El tiempo de ejecución de la suite completa de tests es menor a 5 minutos
- **SC-019**: Todas las operaciones de escritura (create, update, reserve stock) generan eventos de dominio correctamente en el 100% de los casos

#### Integridad de Datos

- **SC-020**: El 100% de productos tienen SKU único (sin duplicados en la base de datos)
- **SC-021**: El 100% de slugs son únicos tanto para productos como para categorías
- **SC-022**: No existen ciclos en la jerarquía de categorías (validación garantizada por constraints y lógica de negocio)
- **SC-023**: El 100% de productos en estado ACTIVE tienen precio válido (> 0) y categoría asignada

#### Event-Driven Integration

- **SC-024**: Todos los eventos de dominio se persisten correctamente en el event store en el 100% de los casos
- **SC-025**: Los eventos de inventario (StockReserved, StockReleased) se procesan por el contexto de Orders con latencia menor a 500ms (percentil 95)
- **SC-026**: Los eventos ProductOutOfStock se envían al contexto de Notification en menos de 1 segundo desde que ocurren

## Assumptions *(opcional)*

### Decisiones de Diseño Asumidas

1. **SKU Format**: Asumimos que el SKU debe tener entre 8-20 caracteres alfanuméricos (puede ajustarse según necesidades del negocio)
2. **Stock Low Threshold**: Asumimos umbral de stock bajo en 10 unidades (configurable)
3. **Slug Generation**: Asumimos generación automática de slug basada en nombre, eliminando caracteres especiales y espacios
4. **Soft Delete**: Asumimos soft delete para productos (estado DELETED) en lugar de eliminación física para mantener historial y referencias
5. **Default Product State**: Asumimos que productos se crean en estado DRAFT por defecto, requiriendo activación explícita
6. **Currency**: Asumimos soporte multi-moneda usando códigos ISO 4217, sin conversión automática (cada producto tiene su moneda fija)
7. **Image Formats**: Asumimos soporte para JPEG, PNG, WebP, GIF (formatos web comunes)
8. **Max Images per Product**: No asumimos límite de imágenes por producto (puede agregarse después según necesidades de storage)
9. **Pagination Defaults**: Asumimos página default 0, tamaño default 20 si no se especifica
10. **Category Depth**: Asumimos soporte para jerarquía de categorías ilimitada (no hay límite de profundidad)
11. **Full-Text Search Language**: Asumimos búsqueda en español como idioma principal para configuración de PostgreSQL full-text search
12. **Event Store**: Asumimos que existe infraestructura de event store compartida (events.domain_events) para persistir eventos
13. **Optimistic Locking**: Asumimos uso de optimistic locking (version column) para concurrency control en operaciones de inventario
14. **API Response Format**: Asumimos DTOs para responses de API (no exponer aggregates directamente)
15. **Authentication**: Asumimos que existe contexto de Identity que maneja autenticación/autorización (este contexto no implementa auth)

### Dependencias Externas

1. **Shared Kernel**: Dependemos de value objects compartidos (Money, Email, Address, etc.) definidos en com.shopnow.shared.kernel
2. **Event Store Schema**: Dependemos del schema events.* para persistencia de domain events
3. **Identity Context**: Dependemos del contexto de Identity para autenticación de administradores (solo validación de permisos, no implementación)
4. **PostgreSQL 17**: Dependemos de características específicas de PostgreSQL 17 (GIN indexes, tsvector, funciones recursivas)
5. **Redis**: Dependemos de Redis para caching (opcional, puede funcionar sin cache)

### Out of Scope

1. **Pricing Strategies**: No se implementan estrategias de pricing complejas (descuentos bulk, pricing dinámico) - eso pertenece al contexto de Promotion
2. **Inventory Forecasting**: No se implementa predicción de demanda o reordenamiento automático - solo gestión de stock actual
3. **Multi-Warehouse**: No se soporta inventario distribuido en múltiples bodegas - solo stock total por producto
4. **Product Variants**: No se implementan variantes de producto (ej: tallas, colores) en esta iteración - cada variante es un producto separado
5. **Product Reviews**: No se implementan reviews/ratings - eso pertenece al contexto de Shopping
6. **Price History**: No se mantiene historial de cambios de precio (solo evento ProductPriceChanged)
7. **Import/Export**: No se implementan funcionalidades de importación/exportación masiva de productos
8. **Image Processing**: No se implementa procesamiento de imágenes (resize, crop, optimization) - se asumen URLs a imágenes ya procesadas
9. **SEO Metadata**: No se implementan meta tags específicos de SEO (pueden agregarse después)
10. **Internationalization (i18n)**: No se implementa soporte multi-idioma para nombres/descripciones de productos en esta iteración
