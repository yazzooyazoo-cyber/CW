package com.yazzooyazoo.cwflash.suit;

/**
 * The suit designs. To add one, add a line here, then its textures in
 * {@code textures/models/suit} and {@code textures/item}, and its item models, names and recipes.
 */
public enum Suit {
    SLIPSTREAM("slipstream", 0x2FC7C4),
    CINDERLINE("cinderline", 0xE8762B),
    NIGHTGLASS("nightglass", 0x9A7CFF);

    public final String id;
    /** The colour of a ring holding this suit, as 0xRRGGBB. */
    public final int ringColor;

    Suit(String id, int ringColor) {
        this.id = id;
        this.ringColor = ringColor;
    }
}
