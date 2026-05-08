package io.github.flemmli97.improvedmobs.forge.esm.api;

import java.util.ArrayList;
import java.util.List;

public final class ESMTaskRegistry {
    public static final ESMTaskRegistry INSTANCE = new ESMTaskRegistry();
    private final List<ITaskAddition> additions = new ArrayList<>();

    public void registerTaskAddition(ITaskAddition add) {
        if (add != null && !this.additions.contains(add)) {
            this.additions.add(add);
        }
    }

    public List<ITaskAddition> getAllAdditions() {
        return this.additions;
    }
}