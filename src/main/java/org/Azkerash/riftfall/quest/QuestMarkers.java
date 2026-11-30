package org.Azkerash.riftfall.quest;

/** Viewer-specific quest states shared by every NPC quest provider. */
public final class QuestMarkers {
    public enum Icon {
        AVAILABLE,
        WOOD,
        STONE,
        METAL,
        FURNISHINGS,
        TOOL,
        READY
    }

    public record Marker(Icon icon, boolean attention) {}

    private QuestMarkers() {}
}
