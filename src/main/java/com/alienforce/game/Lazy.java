package com.alienforce.game;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import lombok.Getter;

/// This class is read only either by once a supplier is called or the value being provided.
///
/// @param <ValueType> The value type that is contained within.
/// @author Peter Wilson
@Getter
final class Lazy<ValueType> {

    private ValueType value;
    private Supplier<ValueType> supplier;
    private boolean isLoaded;

    /// Constructor
    ///
    /// @param supplier the supplier that can generate the computed value. The value can be nullable.
    private Lazy(final Supplier<ValueType> supplier) {
        this.supplier = Objects.requireNonNull(supplier);
    }

    /// Special Constructor to ensure that values themselves can be Suppliers
    ///
    /// @param value   the actual value
    /// @param ignored Not used
    private Lazy(final ValueType value, boolean ignored) {
        isLoaded = true;
        this.value = value;
    }

    /// Creates a lazy value whose supplier is called on first access.
    ///
    /// @param <ElementType> the type of value or entity produced
    /// @param supplier the supplier used to compute the value on first access
    /// @return the unevaluated lazy container
    public static <ElementType> Lazy<ElementType> of(final Supplier<ElementType> supplier) {
        return new Lazy<>(supplier);
    }

    /// Creates a lazy container for an already available, possibly null value.
    ///
    /// @param <ElementType> the type of value or entity produced
    /// @param value the value
    /// @return the initialized lazy container
    public static <ElementType> Lazy<ElementType> ofValue(final ElementType value) {
        return new Lazy<>(value, false);
    }

    /// Returns the cached value, computing it from the supplier on first access.
    ///
    /// @return the value, or an empty optional if the computed value is `null`
    Optional<ValueType> get() {
        if (isLoaded) {
            return Optional.ofNullable(value);
        }

        value = supplier.get();
        isLoaded = true;
        return Optional.ofNullable(value);
    }

    /// Returns the stream of the value. If the value is not loaded then it will be constructed from the supplier.
    ///
    /// @return a Stream of ValueType.
    Stream<ValueType> stream() {
        return get().stream();
    }
}
