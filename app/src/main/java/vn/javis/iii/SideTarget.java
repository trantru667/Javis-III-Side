package vn.javis.iii;

/** A blank composer has no persisted chat ID until the normal Send path creates one. */
final class SideTarget {
    private static long sequence;
    final String key;
    final boolean draft;

    SideTarget(String id) {
        draft = id == null || id.trim().isEmpty();
        key = draft ? "javis-local-draft/" + (++sequence) : id;
    }

    boolean promotes(String created) {
        return draft && created != null && !created.trim().isEmpty();
    }
}
