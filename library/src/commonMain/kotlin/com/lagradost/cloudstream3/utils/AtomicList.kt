package com.lagradost.cloudstream3.utils

import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

open class AtomicList<E>(
    protected val backingList: MutableList<E> = mutableListOf()
) : List<E> {
    @PublishedApi
    internal val lock = SynchronizedObject()

    inline fun <T> withLock(action: () -> T): T = synchronized(lock) { action() }

    override val size: Int
        get() = synchronized(lock) { backingList.size }

    override fun contains(element: E): Boolean = synchronized(lock) { backingList.contains(element) }

    override fun containsAll(elements: Collection<E>): Boolean = synchronized(lock) { backingList.containsAll(elements) }

    override fun get(index: Int): E = synchronized(lock) { backingList[index] }

    override fun indexOf(element: E): Int = synchronized(lock) { backingList.indexOf(element) }

    override fun isEmpty(): Boolean = synchronized(lock) { backingList.isEmpty() }

    override fun iterator(): Iterator<E> = synchronized(lock) { backingList.toList().iterator() }

    override fun lastIndexOf(element: E): Int = synchronized(lock) { backingList.lastIndexOf(element) }

    override fun listIterator(): ListIterator<E> = synchronized(lock) { backingList.toList().listIterator() }

    override fun listIterator(index: Int): ListIterator<E> = synchronized(lock) { backingList.toList().listIterator(index) }

    override fun subList(fromIndex: Int, toIndex: Int): List<E> = synchronized(lock) { backingList.toList().subList(fromIndex, toIndex) }

    fun filter(predicate: (E) -> Boolean): AtomicList<E> = synchronized(lock) {
        AtomicList(backingList.filter(predicate).toMutableList())
    }

    fun <K> distinctBy(selector: (E) -> K): AtomicList<E> = synchronized(lock) {
        AtomicList(backingList.distinctBy(selector).toMutableList())
    }

    operator fun plus(element: E): AtomicList<E> = synchronized(lock) {
        AtomicList((backingList + element).toMutableList())
    }

    operator fun plus(elements: Collection<E>): AtomicList<E> = synchronized(lock) {
        AtomicList((backingList + elements).toMutableList())
    }

    override fun equals(other: Any?): Boolean = synchronized(lock) { backingList == other }

    override fun hashCode(): Int = synchronized(lock) { backingList.hashCode() }

    override fun toString(): String = synchronized(lock) { backingList.toString() }
}

class AtomicMutableList<E>(
    backingList: MutableList<E> = mutableListOf()
) : AtomicList<E>(backingList), MutableList<E> {

    override fun add(element: E): Boolean = synchronized(lock) { backingList.add(element) }

    override fun add(index: Int, element: E) = synchronized(lock) { backingList.add(index, element) }

    override fun addAll(index: Int, elements: Collection<E>): Boolean = synchronized(lock) { backingList.addAll(index, elements) }

    override fun addAll(elements: Collection<E>): Boolean = synchronized(lock) { backingList.addAll(elements) }

    override fun clear() = synchronized(lock) { backingList.clear() }

    override fun iterator(): MutableIterator<E> = synchronized(lock) { backingList.toMutableList().iterator() }

    override fun listIterator(): MutableListIterator<E> = synchronized(lock) { backingList.toMutableList().listIterator() }

    override fun listIterator(index: Int): MutableListIterator<E> = synchronized(lock) { backingList.toMutableList().listIterator(index) }

    override fun remove(element: E): Boolean = synchronized(lock) { backingList.remove(element) }

    override fun removeAll(elements: Collection<E>): Boolean = synchronized(lock) { backingList.removeAll(elements) }

    override fun removeAt(index: Int): E = synchronized(lock) { backingList.removeAt(index) }

    override fun retainAll(elements: Collection<E>): Boolean = synchronized(lock) { backingList.retainAll(elements) }

    override fun set(index: Int, element: E): E = synchronized(lock) { backingList.set(index, element) }

    override fun subList(fromIndex: Int, toIndex: Int): MutableList<E> = synchronized(lock) { backingList.toMutableList().subList(fromIndex, toIndex) }
}
