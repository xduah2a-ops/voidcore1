package pl.voidmc.core.punish;

import java.util.UUID;

public final class Punishment {
    public enum Type { BAN, MUTE }

    public final Type type;
    public final UUID uuid;
    public final String name;
    public final String admin;
    public final String reason;
    public final long created;
    public final long expires; // -1 = permanentny

    public Punishment(Type type, UUID uuid, String name, String admin, String reason, long created, long expires) {
        this.type = type;
        this.uuid = uuid;
        this.name = name;
        this.admin = admin;
        this.reason = reason;
        this.created = created;
        this.expires = expires;
    }

    public boolean isPermanent() {
        return expires < 0;
    }

    public boolean isExpired() {
        return expires >= 0 && System.currentTimeMillis() >= expires;
    }

    public long remaining() {
        return isPermanent() ? -1 : Math.max(0, expires - System.currentTimeMillis());
    }
}
