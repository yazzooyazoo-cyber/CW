package com.yazzooyazoo.cwflash.power;

/**
 * The power keys a player can press. Every power decides for itself what each one does,
 * so a speedster can use UP to shift gear while another metahuman uses it for something else.
 */
public enum PowerInput {
    TOGGLE,
    UP,
    DOWN,
    ABILITY_1,
    ABILITY_2,
    ABILITY_3
}
