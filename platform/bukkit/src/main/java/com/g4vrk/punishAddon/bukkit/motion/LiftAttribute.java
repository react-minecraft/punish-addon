package com.g4vrk.punishAddon.bukkit.motion;

import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Optional Paper attributes. Never changes a base value or saves a modifier to player data.
 */
final class LiftAttribute {

    private static final Method ADD_TRANSIENT = transientMethod();

    private final AttributeInstance instance;
    private final AttributeModifier modifier;

    private LiftAttribute(
            final @NotNull AttributeInstance instance,
            final @NotNull AttributeModifier modifier
    ) {

        this.instance = instance;
        this.modifier = modifier;

    }

    private static @Nullable Method transientMethod() {

        try {
            return AttributeInstance.class.getMethod("addTransientModifier", AttributeModifier.class);
        } catch (final NoSuchMethodException unsupported) {
            return null;
        }

    }

    static @Nullable Attribute resolve(
            final @NotNull String name
    ) {

        try {
            return (Attribute) Attribute.class.getField(name).get(null);
        } catch (final ReflectiveOperationException unsupported) {
            return null;
        }

    }

    static @Nullable LiftAttribute attach(
            final @NotNull Player player,
            final @Nullable Attribute type,
            final double amount
    ) {

        if (type == null || ADD_TRANSIENT == null) {
            return null;
        }
        final AttributeInstance instance = player.getAttribute(type);
        if (instance == null) {
            return null;
        }
        final AttributeModifier modifier = new AttributeModifier(
                UUID.randomUUID(), "react.punish.lift", amount, AttributeModifier.Operation.MULTIPLY_SCALAR_1
        );
        try {
            ADD_TRANSIENT.invoke(instance, modifier);
            return new LiftAttribute(instance, modifier);
        } catch (final ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot apply temporary scene attribute", failure);
        }

    }

    void remove() {

        this.instance.removeModifier(this.modifier);

    }

}
