package net.seraphina.ninecun_lingtai.common.flight;

import net.seraphina.ninecun_lingtai.api.cultivation.CultivationRealm;

import java.util.Arrays;
import java.util.Optional;

public enum LightFlightStyle {
    LIGHT("light", 50.0F / 3.0F),
    AIR_WALKING("air_walking", 50.0F / 23.453724F);

    private final String serializedName;
    private final float maximumFlightSpeed;

    LightFlightStyle(String serializedName, float maximumFlightSpeed) {
        this.serializedName = serializedName;
        this.maximumFlightSpeed = maximumFlightSpeed;
    }

    public String getSerializedName() {
        return this.serializedName;
    }

    public float limitFlightSpeed(float flightSpeed) {
        return Math.min(flightSpeed, this.maximumFlightSpeed);
    }

    public static Optional<LightFlightStyle> forRealm(CultivationRealm realm) {
        if (realm == CultivationRealm.GOLDEN_CORE) {
            return Optional.of(LIGHT);
        }
        if (realm.getRank() >= CultivationRealm.NASCENT_SOUL.getRank()) {
            return Optional.of(AIR_WALKING);
        }
        return Optional.empty();
    }

    public static LightFlightStyle fromOrdinal(int ordinal) {
        LightFlightStyle[] styles = values();
        return ordinal >= 0 && ordinal < styles.length ? styles[ordinal] : LIGHT;
    }

    public static LightFlightStyle fromSerializedName(String serializedName) {
        return Arrays.stream(values())
                .filter(style -> style.serializedName.equals(serializedName))
                .findFirst()
                .orElse(LIGHT);
    }
}
