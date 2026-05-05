package me.tiaggy.braqit.infrastructure.xml;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import me.tiaggy.braqit.domain.model.Player;
import me.tiaggy.braqit.domain.port.PlayerRepository;
import me.tiaggy.braqit.domain.port.RosterImporter;
import me.tiaggy.braqit.domain.usecase.PlayerUseCase;
import me.tiaggy.braqit.domain.validation.Validators;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;

public class DomRosterImporter implements RosterImporter {

    private static final Logger log = LoggerFactory.getLogger(DomRosterImporter.class);

    private final PlayerRepository players;
    private final PlayerUseCase playerUseCase;

    public DomRosterImporter(PlayerRepository players, PlayerUseCase playerUseCase) {
        this.players = players;
        this.playerUseCase = playerUseCase;
    }

    @Override
    public int importFromFile(File file) throws Exception {
        try (FileInputStream fis = new FileInputStream(file)) {
            return importFromStream(fis);
        }
    }

    @Override
    public int importFromStream(InputStream stream) throws Exception {
        DocumentBuilderFactory dbf = secureBuilder();
        DocumentBuilder db = dbf.newDocumentBuilder();
        Document doc = db.parse(stream);
        doc.getDocumentElement().normalize();
        NodeList list = doc.getElementsByTagName("player");
        int imported = 0;
        for (int i = 0; i < list.getLength(); i++) {
            Node node = list.item(i);
            if (node.getNodeType() != Node.ELEMENT_NODE) continue;
            Element e = (Element) node;
            String fullName = textOf(e, "fullName");
            String fideId   = textOf(e, "fideId");
            String country  = textOf(e, "country");
            String phone    = textOf(e, "phone");
            String iban     = textOf(e, "iban");

            if (fullName == null || fullName.isBlank()) {
                log.warn("Skipping player with no fullName at index {}", i);
                continue;
            }
            if (!Validators.isFideId(fideId) || !Validators.isCountry(country)
                    || !Validators.isPhone(phone) || !Validators.isIban(iban)) {
                log.warn("Skipping player {} — invalid field", fullName);
                continue;
            }
            Player p = Player.builder()
                    .fullName(fullName)
                    .fideId(fideId)
                    .country(country == null ? null : country.toUpperCase())
                    .phone(phone)
                    .iban(iban)
                    .build();
            long id = players.insert(p);
            p.setId(id);
            playerUseCase.createUserAccountFor(p);
            imported++;
        }
        return imported;
    }

    private static String textOf(Element parent, String childTag) {
        NodeList list = parent.getElementsByTagName(childTag);
        if (list.getLength() == 0) return null;
        return list.item(0).getTextContent();
    }

    private static DocumentBuilderFactory secureBuilder() throws ParserConfigurationException {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        dbf.setFeature("http://xml.org/sax/features/external-general-entities", false);
        dbf.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        dbf.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        dbf.setXIncludeAware(false);
        dbf.setExpandEntityReferences(false);
        return dbf;
    }
}
