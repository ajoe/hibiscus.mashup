/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.19): Wörter, die in der Beschreibung einer Bankseite lesbar bleiben dürfen.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils.aufbau;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Allgemeine Wörter von Bankseiten. Alles andere erscheint in einem Aufbau als X, also auch jeder Name und jeder Händler.
 * Hier dürfen deshalb nur Wörter stehen, die nichts über eine Person verraten.
 */
final class Wortschatz {
   /** Zusammensetzungen: Jedes Wort, das so anfängt, ist ein Fachwort. */
   private static final List<String> ANFAENGE = List.of(
      "abmeld", "abrechnung", "account", "aktualisier", "anmeld", "auslogg", "balance", "benutzer", "bestätig", "booking", "buchung", "cookie", "dokument",
      "download", "einlogg", "einstellung", "export", "freigabe", "gesamtsaldo", "girokonto", "herunterlad", "kontoauszug", "kontoauszüg", "kontodetail",
      "kontonummer", "kontostand", "kontoumsätz", "kontoübersicht", "kreditkarte", "kreditrahmen", "logout", "passwor", "password", "payment", "statement",
      "tagesgeld", "transaction", "transaktion", "umsatz", "umsätz", "verfügbar", "verwendungszweck", "zahlung", "zustimm", "überweis"
   );

   private static final Set<String> WOERTER = woerter("""
      a ab abbrechen abbruch abgelehnt abgelehnte abgeschlossen ablauf ablehnen absenden absender abweichend adresse aktion aktionen aktiv aktivieren aktuell
      aktuelle aktueller aktuelles akzeptieren alle allem allen aller alles allgemein als alt alte alter am an anderen andere ändern änderung angaben
      angebot angebote anlage anlagen anlegen ansehen ansicht antrag anzahl anzeigen app april art auf aufträge auftrag auftraggeber auftragsart aus ausblenden ausfüllen
      ausgabe ausgaben ausgang ausgewählt ausstehend auswahl auswählen ausweis auszahlung auszug auszüge august authentifizierung autorisierung automatisch
      bank banking bankleitzahl bar bargeld barrierefreiheit bearbeiten bearbeitung bedingungen beenden begünstigter bei beleg belegdatum belastung bereich bereits
      beschreibung bestand betrag beträge betreff bezeichnung bic bis bisher bisherige bitte blz brutto
      code csv
      daten datei datenschutz datum dauerauftrag daueraufträge dauer debit deutsch depot depots details dezember die der das dem den des dialog dialogfenster diese dieser dieses drucken
      e ec ein eine einem einen einer eines einblenden einfach eingabe eingaben eingang eingeben eingehend einheit einnahmen einwilligung einzahlung elemente empfänger ende enddatum endsaldo englisch
      entwurf erfolgreich erforderlich erhalten erneut ersten erste erster erweitert erweiterte es eur euro
      fällig fälligkeit falsch favoriten februar fehler fehlgeschlagen fenster festgeld filter filtern finanzstatus fortfahren fragen frei freistellungsauftrag für funktion funktionen
      gebucht gebuchte gebühr gebühren geheimzahl gehe geld gerät gesamt gesamtbetrag geschlossen gesendet gespeichert gestern gesucht gültig guthaben gutschrift gutschriften
      haben habenzinsen handynummer häufige hauptmenü heute hier hilfe hinweis hinweise hinzufügen
      iban ihr ihre ihrem ihren ihrer im impressum in info information informationen inhaber inhalt inkl ist
      ja jahr jahre jahren januar jetzt juli juni
      kalender karte karten karteninhaber kartennummer kategorie kategorien kein keine keinen kennung konditionen konfiguration kontakt konten konto kontoart kontobezeichnung kontoinhaber
      kopieren korrekt kredit kunde kunden kundenkennung kundennummer kundenservice kurs
      laden lädt lastschrift lastschriften laufend laufzeit leer leider letzte letzten letzter letztes limit link liste löschen
      mai mastercard märz maximal mehr mein meine meinen meiner meldung menü mindestbetrag minus mit mitteilung mitteilungen mobil mobile mobiltan mobilfunknummer möchten monat monate monaten monatlich mtan
      nach nachricht nachrichten name navigation nein netto neu neue neuen neuer neues nicht noch november nr nummer nur
      oder offen offene offener oktober ok online onlinebanking optional optionen ordner
      partner pdf per persönliche pflichtfeld pin plus portal postbox posteingang postfach prozent profil prüfen prüfung
      quittung
      rechnung rechnungen rechnungsbetrag rechnungsdatum referenz registrieren rückgängig rückzahlung
      saldo schließen schritt schritte sekunden seite seiten senden sepa september service sicher sicherheit sicherheitscode sicherheitsverfahren sie sind sms soll sollzinsen sonstige sortieren
      sparen sparkonto sparziel sparziele speichern sperren sprache stand start startdatum starten startseite status steuer steuern stornieren storniert storno suche suchen suchergebnisse summe
      tag tage tagen tan telefon termin text typ
      über übersicht übertrag übertragen um umbuchung und unbekannt ungültig unser unsere unten unterlagen ursprungsbetrag
      valuta vereinbarung verfahren verfügen verlauf version versuchen vertrag verträge verwalten verwaltung visa vom von vor vorgang vorgemerkt vorgemerkte vorherige vorheriger vorlage vorlagen vormerkung
      währung wählen war warten was website weiter weitere weiteren weiteres wenn werden wert wertpapiere wertstellung wertstellungsdatum widerrufen wie wiederholen willkommen wird woche wochen wurde wurden
      dd hh jj jjjj mm tt yyyy zeige zeigen zeit zeitraum ziel zins zinsen zinssatz zu zugang zugangsdaten zum zur zurück zurücksetzen zusammenfassung zuletzt zwischen zwischensumme zwischenstand
      accept actions active add all amount and any apply available back bank before begin button cancel card cards category change choose close code confirm contact continue copy counterparty create credit currency current customer
      date day days debit decline default delete deny description details dialog document documents due each edit email end enter error expand failed fees field file files filter first footer from
      header help hide home iban id identification in info input invalid is language last less limit list load loading log login main menu message messages mobile month months more my name new next no not number
      of ok on open or order other our out overview page pages paid pay pending period phone please previous print privacy profile purpose recipient reference refresh reject remember required reset result results retry
      save savings search security see select send sender settings show sign since sort start state status step submit success sum support table terms this to today total transfer transfers type
      until update upload user username value verification verify view wait was welcome with year years yes you your
      """);

   private Wortschatz() {
   }

   private static Set<String> woerter(String liste) {
      return Arrays.stream(liste.trim().split("\\s+")).collect(Collectors.toUnmodifiableSet());
   }

   static boolean enthaelt(String wort) {
      String klein = wort.toLowerCase(Locale.GERMAN);
      return WOERTER.contains(klein) || ANFAENGE.stream().anyMatch(klein::startsWith);
   }
}
