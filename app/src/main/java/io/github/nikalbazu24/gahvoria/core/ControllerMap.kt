package io.github.nikalbazu24.gahvoria.core

/**
 * Physical controller buttons supported by Gahvoria (AYN Thor, Xbox, PlayStation, Switch, generic Bluetooth/USB).
 * Android KeyEvent constants are stored as plain integers so [core] stays pure JVM and testable with JUnit.
 */
enum class GamepadButtonId(val id: String, val label: String, val keycode: Int) {
    A("a", "A", 96),
    B("b", "B", 97),
    C("c", "C", 98),
    X("x", "X", 99),
    Y("y", "Y", 100),
    Z("z", "Z", 101),
    L1("l1", "L1", 102),
    R1("r1", "R1", 103),
    L2("l2", "L2", 104),
    R2("r2", "R2", 105),
    L3("l3", "L3", 106),
    R3("r3", "R3", 107),
    START("start", "Start", 108),
    SELECT("select", "Select", 109);

    companion object {
        fun byId(id: String) = entries.firstOrNull { it.id == id }
        fun byKeycode(code: Int) = entries.firstOrNull { it.keycode == code }
    }
}

/**
 * What a physical button or a 2-button combination sends: either an RPG Maker keyboard keycode or a Gahvoria action.
 * Positive [keycode] sends that Android KeyEvent keycode to SDL/mkxp-z; [action] triggers an in-game Gahvoria action.
 */
enum class BindTarget(val id: String, val label: String, val keycode: Int, val action: String? = null) {
    ENTER("enter", "Enter (Confirmar)", 66),
    ESCAPE("esc", "Esc (Cancelar / Menú)", 111),
    SHIFT("shift", "Shift (Correr / RGSS A)", 59),
    KEY_A("ka", "Tecla A (RGSS X)", 29),
    KEY_S("ks", "Tecla S (RGSS Y)", 47),
    KEY_D("kd", "Tecla D (RGSS Z)", 32),
    KEY_Q("kq", "Tecla Q (L)", 45),
    KEY_W("kw", "Tecla W (R)", 51),
    KEY_C("kc", "Tecla C", 31),
    KEY_X("kx", "Tecla X", 52),
    KEY_Z("kz", "Tecla Z", 54),
    SPACE("space", "Espacio", 62),
    F1("f1", "Tecla F1 (Controles)", 131),
    F5("f5", "Tecla F5", 135),
    F8("f8", "Tecla F8 (Rápida)", 138),
    F9("f9", "Tecla F9 (Debug)", 139),
    TURBO("act_turbo", "Turbo (1x → 4x)", -1, "turbo"),
    AUTOFIRE("act_autofire", "Auto Fire (alternar)", -1, "autofire"),
    KEYBOARD("act_keyboard", "Teclado virtual", -1, "keyboard"),
    TOGGLE_TOUCH("act_touch", "Ocultar / mostrar táctiles", -1, "toggle_touch"),
    QUICK_MENU("act_menu", "Menú rápido", -1, "quick_menu"),
    SCREENSHOT("act_shot", "Captura de pantalla", -1, "screenshot"),
    NONE("none", "Sin asignar", -1, null);

    val isAction get() = action != null

    companion object {
        fun byId(id: String) = entries.firstOrNull { it.id == id }
    }
}

/** Two physical buttons held together to trigger a key or Gahvoria action. */
data class ButtonCombo(val first: GamepadButtonId, val second: GamepadButtonId, val target: BindTarget) {
    val valid get() = first != second && target != BindTarget.NONE
}

/**
 * Full physical controller mapping (single buttons + combos). Serialized as a compact text specification so it can
 * be kept in settings and sent straight to [GameActivity] via intent extra. Broken pieces are ignored cleanly.
 */
data class ControllerProfile(
    val bindings: Map<GamepadButtonId, BindTarget> = defaultBindings(),
    val combos: List<ButtonCombo> = defaultCombos(),
) {
    fun targetFor(button: GamepadButtonId): BindTarget = bindings[button] ?: defaultBindings()[button] ?: BindTarget.NONE

    fun withBinding(button: GamepadButtonId, target: BindTarget): ControllerProfile =
        copy(bindings = bindings + (button to target))

    fun withCombo(combo: ButtonCombo): ControllerProfile {
        if (!combo.valid) return this
        val filtered = combos.filterNot {
            (it.first == combo.first && it.second == combo.second) ||
                (it.first == combo.second && it.second == combo.first)
        }
        return copy(combos = filtered + combo)
    }

    fun withoutCombo(index: Int): ControllerProfile =
        if (index in combos.indices) copy(combos = combos.filterIndexed { i, _ -> i != index }) else this

    val isDefault get() = bindings == defaultBindings() && combos == defaultCombos()

    /** Compact wire format: "b:a=enter,b=esc,...|c:select+r1=act_turbo;select+start=act_menu" */
    fun encode(): String {
        val b = GamepadButtonId.entries.joinToString(",") { btn -> "${btn.id}=${targetFor(btn).id}" }
        val c = combos.filter { it.valid }.joinToString(";") { "${it.first.id}+${it.second.id}=${it.target.id}" }
        return "b:$b|c:$c"
    }

    companion object {
        fun defaultBindings(): Map<GamepadButtonId, BindTarget> = mapOf(
            GamepadButtonId.A to BindTarget.ENTER,
            GamepadButtonId.B to BindTarget.ESCAPE,
            GamepadButtonId.C to BindTarget.KEY_C,
            GamepadButtonId.X to BindTarget.SHIFT,
            GamepadButtonId.Y to BindTarget.KEY_A,
            GamepadButtonId.Z to BindTarget.KEY_D,
            GamepadButtonId.L1 to BindTarget.KEY_Q,
            GamepadButtonId.R1 to BindTarget.KEY_W,
            GamepadButtonId.L2 to BindTarget.KEY_S,
            GamepadButtonId.R2 to BindTarget.KEY_D,
            GamepadButtonId.L3 to BindTarget.KEY_S,
            GamepadButtonId.R3 to BindTarget.KEY_D,
            GamepadButtonId.START to BindTarget.ESCAPE,
            GamepadButtonId.SELECT to BindTarget.NONE,
        )

        fun defaultCombos(): List<ButtonCombo> = listOf(
            ButtonCombo(GamepadButtonId.SELECT, GamepadButtonId.R1, BindTarget.TURBO),
            ButtonCombo(GamepadButtonId.SELECT, GamepadButtonId.L1, BindTarget.KEYBOARD),
            ButtonCombo(GamepadButtonId.SELECT, GamepadButtonId.START, BindTarget.QUICK_MENU),
        )

        val DEFAULT = ControllerProfile()

        fun decode(spec: String?): ControllerProfile {
            if (spec.isNullOrBlank()) return DEFAULT
            val binds = defaultBindings().toMutableMap()
            var combos = defaultCombos()
            var hasComboSection = false
            for (section in spec.split('|')) {
                when {
                    section.startsWith("b:") -> {
                        for (entry in section.removePrefix("b:").split(',')) {
                            val parts = entry.split('=')
                            if (parts.size != 2) continue
                            val btn = GamepadButtonId.byId(parts[0].trim()) ?: continue
                            val target = BindTarget.byId(parts[1].trim()) ?: continue
                            binds[btn] = target
                        }
                    }
                    section.startsWith("c:") -> {
                        hasComboSection = true
                        val parsed = ArrayList<ButtonCombo>()
                        val body = section.removePrefix("c:")
                        if (body.isNotBlank()) {
                            for (entry in body.split(';')) {
                                val eq = entry.split('=')
                                if (eq.size != 2) continue
                                val pair = eq[0].split('+')
                                if (pair.size != 2) continue
                                val b1 = GamepadButtonId.byId(pair[0].trim()) ?: continue
                                val b2 = GamepadButtonId.byId(pair[1].trim()) ?: continue
                                val target = BindTarget.byId(eq[1].trim()) ?: continue
                                val combo = ButtonCombo(b1, b2, target)
                                if (combo.valid) parsed += combo
                            }
                            combos = if (parsed.isEmpty()) defaultCombos() else parsed
                        } else {
                            combos = emptyList()
                        }
                    }
                }
            }
            return ControllerProfile(binds, if (hasComboSection) combos else defaultCombos())
        }
    }
}
