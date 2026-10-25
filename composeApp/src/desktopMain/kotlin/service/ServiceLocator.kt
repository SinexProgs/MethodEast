package service

import kotlin.reflect.KClass

object ServiceLocator {
    @PublishedApi internal val factories = mutableMapOf<KClass<*>, () -> Any>()
    @PublishedApi internal val singletons = mutableMapOf<KClass<*>, Any>()

    inline fun <reified T : Any> factory(noinline create: () -> T) {
        factories[T::class] = create
    }

    inline fun <reified T : Any> singleton(noinline create: () -> T) {
        factories[T::class] = { singletons.getOrPut(T::class, create) }
    }

    inline fun <reified T : Any> get(): T {
        val create = factories[T::class]
            ?: error("Service ${T::class.simpleName} is not registered")
        return create() as T
    }

    fun reset() {
        factories.clear()
        singletons.clear()
    }
}