package me.tiaggy.braqit.infrastructure.xml;

import me.tiaggy.braqit.domain.model.Match;
import me.tiaggy.braqit.domain.model.Player;
import me.tiaggy.braqit.domain.model.Registration;
import me.tiaggy.braqit.domain.model.Tournament;
import me.tiaggy.braqit.domain.port.MatchRepository;
import me.tiaggy.braqit.domain.port.PlayerRepository;
import me.tiaggy.braqit.domain.port.RegistrationRepository;
import me.tiaggy.braqit.domain.port.TournamentExporter;
import me.tiaggy.braqit.domain.port.TournamentRepository;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.File;
import java.util.List;

public class DomTournamentExporter implements TournamentExporter {

    private final TournamentRepository tournaments;
    private final PlayerRepository players;
    private final RegistrationRepository registrations;
    private final MatchRepository matches;

    public DomTournamentExporter(TournamentRepository tournaments,
                                 PlayerRepository players,
                                 RegistrationRepository registrations,
                                 MatchRepository matches) {
        this.tournaments = tournaments;
        this.players = players;
        this.registrations = registrations;
        this.matches = matches;
    }

    @Override
    public void exportTournament(long tournamentId, File out) throws Exception {
        Tournament t = tournaments.findById(tournamentId).orElseThrow();
        List<Registration> regs = registrations.findByTournament(tournamentId);
        List<Match> ms = matches.findByTournament(tournamentId);

        DocumentBuilderFactory dbf = secureBuilder();
        DocumentBuilder db = dbf.newDocumentBuilder();
        Document doc = db.newDocument();
        Element root = doc.createElement("tournamentExport");
        root.setAttribute("version", "1.0");
        doc.appendChild(root);

        Element te = doc.createElement("tournament");
        te.setAttribute("id", String.valueOf(t.getId()));
        addText(doc, te, "name", t.getName());
        addText(doc, te, "sport", t.getSport().name());
        addText(doc, te, "format", t.getFormat().name());
        addText(doc, te, "startDate", String.valueOf(t.getStartDate()));
        addText(doc, te, "endDate", String.valueOf(t.getEndDate()));
        addText(doc, te, "location", t.getLocation());
        addText(doc, te, "status", t.getStatus().name());
        root.appendChild(te);

        Element regsEl = doc.createElement("registrations");
        for (Registration r : regs) {
            Element re = doc.createElement("registration");
            Player p = players.findById(r.getPlayerId()).orElse(null);
            re.setAttribute("playerId", String.valueOf(r.getPlayerId()));
            if (r.getSeed() != null) re.setAttribute("seed", String.valueOf(r.getSeed()));
            if (p != null) {
                addText(doc, re, "fullName", p.getFullName());
                addText(doc, re, "country", p.getCountry());
            }
            regsEl.appendChild(re);
        }
        root.appendChild(regsEl);

        Element matchesEl = doc.createElement("matches");
        for (Match m : ms) {
            Element me = doc.createElement("match");
            me.setAttribute("id", String.valueOf(m.getId()));
            me.setAttribute("round", String.valueOf(m.getRoundNumber()));
            me.setAttribute("order", String.valueOf(m.getMatchOrder()));
            me.setAttribute("status", m.getStatus().name());
            if (m.getPlayer1Id() != null) addText(doc, me, "player1Id", String.valueOf(m.getPlayer1Id()));
            if (m.getPlayer2Id() != null) addText(doc, me, "player2Id", String.valueOf(m.getPlayer2Id()));
            if (m.getWinnerId() != null) addText(doc, me, "winnerId", String.valueOf(m.getWinnerId()));
            if (m.getScoreText() != null) addText(doc, me, "score", m.getScoreText());
            if (m.getPlayedAt() != null) addText(doc, me, "playedAt", m.getPlayedAt().toString());
            matchesEl.appendChild(me);
        }
        root.appendChild(matchesEl);

        TransformerFactory tf = TransformerFactory.newInstance();
        tf.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        tf.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
        Transformer tr = tf.newTransformer();
        tr.setOutputProperty(OutputKeys.INDENT, "yes");
        tr.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
        tr.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        tr.transform(new DOMSource(doc), new StreamResult(out));
    }

    private static void addText(Document doc, Element parent, String tag, String value) {
        Element e = doc.createElement(tag);
        if (value != null) e.setTextContent(value);
        parent.appendChild(e);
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
