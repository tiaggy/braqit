package me.tiaggy.braqit.domain.port;

import java.io.File;
import java.io.InputStream;

public interface RosterImporter {
    int importFromFile(File file) throws Exception;
    int importFromStream(InputStream in) throws Exception;
}
