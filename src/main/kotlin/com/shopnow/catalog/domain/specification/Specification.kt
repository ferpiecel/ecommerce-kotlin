package com.shopnow.catalog.domain.specification

fun interface Specification<T> {
    fun isSatisfiedBy(candidate: T): Boolean
}

class AndSpecification<T>(
    private val left: Specification<T>,
    private val right: Specification<T>
) : Specification<T> {
    override fun isSatisfiedBy(candidate: T): Boolean =
        left.isSatisfiedBy(candidate) && right.isSatisfiedBy(candidate)
}

class OrSpecification<T>(
    private val left: Specification<T>,
    private val right: Specification<T>
) : Specification<T> {
    override fun isSatisfiedBy(candidate: T): Boolean =
        left.isSatisfiedBy(candidate) || right.isSatisfiedBy(candidate)
}

class NotSpecification<T>(
    private val spec: Specification<T>
) : Specification<T> {
    override fun isSatisfiedBy(candidate: T): Boolean =
        !spec.isSatisfiedBy(candidate)
}

infix fun <T> Specification<T>.and(other: Specification<T>): Specification<T> = AndSpecification(this, other)
infix fun <T> Specification<T>.or(other: Specification<T>): Specification<T> = OrSpecification(this, other)
operator fun <T> Specification<T>.not(): Specification<T> = NotSpecification(this)
