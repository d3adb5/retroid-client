package local.retroid.client.protocol.actions;

import static local.retroid.client.protocol.ActionProtocol.*;

import java.util.ArrayList;
import java.util.List;
import local.retroid.client.protocol.Fields;
import local.retroid.client.protocol.Sink;
import local.retroid.client.protocol.Writable;

/**
 * One listed shortcut action (docs/SHORTCUT_ACTIONS.md). An action or a toggle writes no {@code kind} (a toggle is
 * known by its {@code on}, as version 2 readers expect); a choice and a range write theirs.
 */
public final class ActionSpec implements Writable {
    /** A choice's option: the value RUN and DONE carry, and the label shown. */
    public static final class Option implements Writable {
        private final String value;
        private final String label;

        public Option(String value, String label) {
            this.value = value;
            this.label = label;
        }

        @Override
        public void writeTo(Sink sink) {
            sink.putString(KEY_VALUE, value);
            sink.putString(KEY_LABEL, label);
        }
    }

    private final Fields fields = new Fields();
    private final String kind;

    private ActionSpec(String kind, String id, String label) {
        this.kind = kind;
        fields.put(KEY_ID, id).put(KEY_LABEL, label);
    }

    public static ActionSpec action(String id, String label) {
        return new ActionSpec(KIND_ACTION, id, label);
    }

    /** {@code on}: its state now. */
    public static ActionSpec toggle(String id, String label, boolean on) {
        ActionSpec spec = new ActionSpec(KIND_TOGGLE, id, label);
        spec.fields.put(KEY_ON, on);
        return spec;
    }

    /** 1 to {@link local.retroid.client.protocol.ActionProtocol#MAX_OPTIONS} options; {@code value} the one now. */
    public static ActionSpec choice(String id, String label, List<Option> options, String value) {
        ActionSpec spec = new ActionSpec(KIND_CHOICE, id, label);
        spec.fields.put(KEY_KIND, KIND_CHOICE).putChildren(KEY_OPTIONS, options).put(KEY_VALUE, value);
        return spec;
    }

    /** Listed only to a LIST of version 3 or more ({@link #forVersion}). */
    public static ActionSpec range(String id, String label, int min, int max, int step, int value) {
        ActionSpec spec = new ActionSpec(KIND_RANGE, id, label);
        spec.fields.put(KEY_KIND, KIND_RANGE).put(KEY_MIN, min).put(KEY_MAX, max).put(KEY_STEP, step)
                .put(KEY_VALUE, value);
        return spec;
    }

    /** KIND_ACTION, KIND_TOGGLE, KIND_CHOICE or KIND_RANGE. */
    public String kind() {
        return kind;
    }

    public ActionSpec summary(String summary) {
        fields.put(KEY_SUMMARY, summary);
        return this;
    }

    /** False while it can't run (version 3). */
    public ActionSpec enabled(boolean enabled) {
        fields.put(KEY_ENABLED, enabled);
        return this;
    }

    /** A range's unit ("dB"). */
    public ActionSpec unit(String unit) {
        fields.put(KEY_UNIT, unit);
        return this;
    }

    /** What a LIST of {@code version} gets: ranges only from version 3 (older ones would list a failing action). */
    public static List<ActionSpec> forVersion(List<ActionSpec> specs, int version) {
        List<ActionSpec> out = new ArrayList<>();
        for (ActionSpec spec : specs) {
            if (version >= 3 || !KIND_RANGE.equals(spec.kind)) {
                out.add(spec);
            }
        }
        return out;
    }

    @Override
    public void writeTo(Sink sink) {
        fields.writeTo(sink);
    }
}
