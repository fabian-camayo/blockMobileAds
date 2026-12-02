package com.blockmobileads.col.domain.model;

public final class ImportResult {
    public final int added;
    public final int skipped;

    public ImportResult(int added, int skipped) {
        this.added = added;
        this.skipped = skipped;
    }
}
