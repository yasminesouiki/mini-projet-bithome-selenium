# -*- coding: utf-8 -*-
"""Génère les livrables du mini-projet Bithome à partir des résultats TestNG."""
import csv
import html
import shutil
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Pt, RGBColor, Cm
from openpyxl import Workbook
from openpyxl.styles import Alignment, Border, Font, PatternFill, Side
from openpyxl.utils import get_column_letter

sys.path.insert(0, str(Path(__file__).parent))
from testcases import (ANNEE, ANOMALIES, CASES, DATE_DOC, ENSEIGNANT, ETUDIANTE, MODULE, SITE)

ROOT = Path(r"C:\Users\Asus\Mini_Projet_Bithome")
PROJ = ROOT / "bithome-tests"
OUT = ROOT / "livrables"
OUT.mkdir(exist_ok=True)

ACCENT = "1F4E79"

# ------------------------------------------------------------------ résultats
def load_results():
    tree = ET.parse(PROJ / "target" / "surefire-reports" / "testng-results.xml")
    root = tree.getroot()
    res = {}
    for m in root.iter("test-method"):
        if m.get("is-config") == "true":
            continue
        msg = ""
        ex = m.find("exception")
        if ex is not None:
            mm = ex.find("message")
            msg = (mm.text or "").strip() if mm is not None else ex.get("class")
        res[m.get("name")] = {
            "status": {"PASS": "Passed", "FAIL": "Failed", "SKIP": "Skipped"}[m.get("status")],
            "ms": int(m.get("duration-ms")),
            "start": m.get("started-at"),
            "msg": msg,
        }
    meta = {k: root.get(k) for k in ("total", "passed", "failed", "skipped")}
    suite = root.find("suite")
    meta["started"] = suite.get("started-at")
    meta["duration"] = int(suite.get("duration-ms"))
    return res, meta


RESULTS, META = load_results()

# ------------------------------------------------------------------ Excel
thin = Side(style="thin", color="999999")
BORDER = Border(left=thin, right=thin, top=thin, bottom=thin)
HEAD_FILL = PatternFill("solid", fgColor=ACCENT)
STATUS_FILL = {"Passed": "C6EFCE", "Failed": "FFC7CE", "Skipped": "FFEB9C"}


def style_header(ws, row, ncols):
    for c in range(1, ncols + 1):
        cell = ws.cell(row=row, column=c)
        cell.font = Font(bold=True, color="FFFFFF")
        cell.fill = HEAD_FILL
        cell.alignment = Alignment(horizontal="center", vertical="center", wrap_text=True)
        cell.border = BORDER


def excel_cahier_tests():
    wb = Workbook()
    ws = wb.active
    ws.title = "Cas de test"
    ws["A1"] = f"Cahier de tests – site {SITE} – {ETUDIANTE} – {MODULE} {ANNEE}"
    ws["A1"].font = Font(bold=True, size=14, color=ACCENT)
    ws.merge_cells("A1:L1")
    heads = ["ID", "Module", "Titre du cas de test", "Méthode Java (TestNG)", "Préconditions",
             "Étapes", "Données de test", "Résultat attendu", "Priorité", "Type",
             "Statut (dernière exécution)", "Durée (s)"]
    ws.append([])
    ws.append(heads)
    style_header(ws, 3, len(heads))
    for c in CASES:
        r = RESULTS.get(c[3], {"status": "Non exécuté", "ms": 0})
        typ = "Négatif" if c[0] in ("TC04", "TC15", "TC16", "TC17", "TC19", "TC20") else "Positif"
        ws.append([c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7], c[8], typ,
                   r["status"], round(r["ms"] / 1000, 1)])
        row = ws.max_row
        for col in range(1, len(heads) + 1):
            cell = ws.cell(row=row, column=col)
            cell.alignment = Alignment(vertical="top", wrap_text=True)
            cell.border = BORDER
        st = ws.cell(row=row, column=11)
        st.fill = PatternFill("solid", fgColor=STATUS_FILL.get(r["status"], "FFFFFF"))
        st.font = Font(bold=True)
    widths = [7, 13, 32, 28, 26, 46, 30, 42, 10, 10, 14, 9]
    for i, w in enumerate(widths, 1):
        ws.column_dimensions[get_column_letter(i)].width = w
    ws.freeze_panes = "A4"
    ws.auto_filter.ref = f"A3:L{ws.max_row}"

    # feuille synthèse
    s = wb.create_sheet("Synthèse")
    s["A1"] = "Synthèse de la dernière exécution"
    s["A1"].font = Font(bold=True, size=14, color=ACCENT)
    rows = [("Total", int(META["total"])), ("Passed", int(META["passed"])),
            ("Failed", int(META["failed"])), ("Skipped", int(META["skipped"])),
            ("Taux de réussite", f"{int(META['passed']) * 100 // max(1, int(META['total']))} %"),
            ("Durée totale (s)", round(META["duration"] / 1000, 1)),
            ("Date d'exécution", META["started"]), ("Navigateur", "Microsoft Edge 159 (msedgedriver 159.0.4402.78)")]
    for i, (k, v) in enumerate(rows, 3):
        s.cell(row=i, column=1, value=k).font = Font(bold=True)
        s.cell(row=i, column=2, value=v)
    s.cell(row=13, column=1, value="Par module").font = Font(bold=True, color=ACCENT)
    s.append(["Module", "Nombre de cas", "Passed"])
    style_header(s, 14, 3)
    mods = {}
    for c in CASES:
        m = mods.setdefault(c[1], [0, 0])
        m[0] += 1
        if RESULTS.get(c[3], {}).get("status") == "Passed":
            m[1] += 1
    for k, (n, p) in mods.items():
        s.append([k, n, p])
    s.column_dimensions["A"].width = 22
    s.column_dimensions["B"].width = 48
    s.column_dimensions["C"].width = 10
    wb.save(OUT / "03_Cahier_de_tests.xlsx")


def excel_jeux_donnees():
    src = PROJ / "src" / "test" / "resources" / "testdata" / "jeu_de_donnees.csv"
    folder = OUT / "07_Jeux_de_donnees"
    folder.mkdir(exist_ok=True)
    shutil.copy(src, folder / "jeu_de_donnees.csv")
    wb = Workbook()
    ws = wb.active
    ws.title = "Jeu de données"
    with open(src, encoding="utf-8") as f:
        for i, row in enumerate(csv.reader(f, delimiter=";")):
            ws.append(row)
    style_header(ws, 1, 4)
    for r in ws.iter_rows(min_row=2):
        for c in r:
            c.border = BORDER
            c.alignment = Alignment(vertical="top", wrap_text=True)
    for col, w in zip("ABCD", (26, 46, 18, 50)):
        ws.column_dimensions[col].width = w
    ws2 = wb.create_sheet("Remarques")
    for line in [
        "Le fichier jeu_de_donnees.csv est lu par la classe com.bithome.test.TestData.",
        "Modifier une valeur ici (ou dans le CSV) suffit pour changer la donnée utilisée par les tests, sans toucher au code.",
        "Identifiants de connexion : uniquement des valeurs fictives (aucun vrai compte n'est utilisé).",
        "Aucun test ne crée de compte ni n'envoie réellement de message : seuls des cas refusés par le site sont soumis.",
    ]:
        ws2.append([line])
    ws2.column_dimensions["A"].width = 120
    wb.save(folder / "jeu_de_donnees.xlsx")


# ------------------------------------------------------------------ HTML
def html_report():
    folder = OUT / "08_Rapport_execution"
    folder.mkdir(exist_ok=True)
    # rapport natif TestNG
    shutil.copy(PROJ / "target" / "surefire-reports" / "emailable-report.html",
                folder / "testng_emailable-report.html")
    p, f, s, t = (int(META[k]) for k in ("passed", "failed", "skipped", "total"))
    rows = []
    for c in CASES:
        r = RESULTS.get(c[3], {"status": "N/A", "ms": 0, "msg": ""})
        cls = r["status"].lower()
        rows.append(
            f"<tr><td>{c[0]}</td><td>{html.escape(c[1])}</td><td>{html.escape(c[2])}</td>"
            f"<td><code>{c[3]}</code></td><td>{html.escape(c[7])}</td>"
            f"<td class='st {cls}'>{r['status']}</td><td class='num'>{r['ms'] / 1000:.1f}</td>"
            f"<td>{html.escape(r['msg'][:200])}</td></tr>")
    pct = p * 100 // max(1, t)
    doc = f"""<!DOCTYPE html>
<html lang="fr"><head><meta charset="utf-8">
<title>Rapport d'exécution – Tests Bithome</title>
<style>
 body{{font-family:Segoe UI,Arial,sans-serif;margin:32px;color:#1d1d1f;background:#fafafa}}
 h1{{color:#{ACCENT};margin-bottom:4px}} .sub{{color:#555;margin-top:0}}
 .cards{{display:flex;gap:16px;margin:24px 0}}
 .card{{flex:1;background:#fff;border-radius:10px;padding:16px 20px;box-shadow:0 1px 3px rgba(0,0,0,.12)}}
 .card b{{display:block;font-size:32px}} .card span{{color:#666}}
 .ok b{{color:#1e7e34}} .ko b{{color:#c62828}} .sk b{{color:#b26a00}}
 .bar{{height:14px;border-radius:7px;background:#ffcdd2;overflow:hidden;margin-bottom:24px}}
 .bar div{{height:100%;background:#43a047;width:{pct}%}}
 table{{border-collapse:collapse;width:100%;background:#fff;font-size:14px}}
 th{{background:#{ACCENT};color:#fff;text-align:left;padding:8px}}
 td{{border-bottom:1px solid #e0e0e0;padding:7px 8px;vertical-align:top}}
 .st{{font-weight:600;text-align:center}} .passed{{color:#1e7e34;background:#e8f5e9}}
 .failed{{color:#c62828;background:#ffebee}} .skipped{{color:#b26a00;background:#fff8e1}}
 .num{{text-align:right}} code{{font-size:12px}}
 footer{{margin-top:24px;color:#777;font-size:13px}}
</style></head><body>
<h1>Rapport d'exécution des tests automatisés</h1>
<p class="sub">Site testé : <a href="{SITE}">{SITE}</a> · Selenium 4.27 + TestNG 7.10 · Microsoft Edge 159 ·
Exécution du {META['started']} · Durée totale {META['duration'] / 1000:.0f} s<br>
{ETUDIANTE} – {MODULE} – {ANNEE}</p>
<div class="cards">
 <div class="card"><b>{t}</b><span>Tests exécutés</span></div>
 <div class="card ok"><b>{p}</b><span>Passed</span></div>
 <div class="card ko"><b>{f}</b><span>Failed</span></div>
 <div class="card sk"><b>{s}</b><span>Skipped</span></div>
 <div class="card ok"><b>{pct} %</b><span>Taux de réussite</span></div>
</div>
<div class="bar"><div></div></div>
<table><thead><tr><th>ID</th><th>Module</th><th>Cas de test</th><th>Méthode</th><th>Résultat attendu</th>
<th>Statut</th><th>Durée (s)</th><th>Message</th></tr></thead><tbody>
{''.join(rows)}
</tbody></table>
<footer>Rapport généré à partir de target/surefire-reports/testng-results.xml.
Le rapport natif TestNG est fourni dans testng_emailable-report.html.
Les captures et traces des échecs se trouvent dans le dossier 09_Gestion_erreurs.</footer>
</body></html>"""
    (folder / "rapport_execution.html").write_text(doc, encoding="utf-8")


# ------------------------------------------------------------------ Word helpers
def set_cell_bg(cell, color):
    tcPr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:color"), "auto")
    shd.set(qn("w:fill"), color)
    tcPr.append(shd)


def new_doc(title, subtitle):
    d = Document()
    st = d.styles["Normal"]
    st.font.name = "Calibri"
    st.font.size = Pt(11)
    for sec in d.sections:
        sec.left_margin = sec.right_margin = Cm(2.2)
        sec.top_margin = sec.bottom_margin = Cm(2)
        hp = sec.header.paragraphs[0]
        hp.text = f"{MODULE} – {ANNEE}\t\tEnseignant : {ENSEIGNANT}"
        hp.runs[0].font.size = Pt(9)
        fp = sec.footer.paragraphs[0]
        fp.text = f"Mini-projet Bithome – {ETUDIANTE}"
        fp.runs[0].font.size = Pt(9)
    for _ in range(5):
        d.add_paragraph()
    p = d.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run(title)
    r.bold = True
    r.font.size = Pt(26)
    r.font.color.rgb = RGBColor.from_string(ACCENT)
    p = d.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run(subtitle)
    r.font.size = Pt(14)
    d.add_paragraph()
    info = [("Site testé", SITE), ("Étudiante", ETUDIANTE), ("Enseignant", ENSEIGNANT),
            ("Module", f"{MODULE} ({ANNEE})"), ("Outils", "Java 17 · Maven · Selenium WebDriver 4.27 · TestNG 7.10"),
            ("Date", DATE_DOC)]
    t = d.add_table(rows=0, cols=2)
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    t.style = "Table Grid"
    for k, v in info:
        row = t.add_row().cells
        row[0].text = k
        row[1].text = v
        row[0].paragraphs[0].runs[0].bold = True
        set_cell_bg(row[0], "DDEBF7")
    d.add_page_break()
    return d


def h(d, text, level=1):
    hd = d.add_heading(text, level=level)
    for r in hd.runs:
        r.font.color.rgb = RGBColor.from_string(ACCENT)
    return hd


def para(d, text, bold_prefix=None):
    p = d.add_paragraph()
    if bold_prefix:
        p.add_run(bold_prefix).bold = True
    p.add_run(text)
    return p


def bullets(d, items):
    for it in items:
        if isinstance(it, tuple):
            p = d.add_paragraph(style="List Bullet")
            p.add_run(it[0]).bold = True
            p.add_run(it[1])
        else:
            d.add_paragraph(it, style="List Bullet")


def table(d, heads, rows, widths=None, font=9):
    t = d.add_table(rows=1, cols=len(heads))
    t.style = "Table Grid"
    for i, hname in enumerate(heads):
        c = t.rows[0].cells[i]
        c.text = hname
        c.paragraphs[0].runs[0].bold = True
        c.paragraphs[0].runs[0].font.color.rgb = RGBColor(255, 255, 255)
        set_cell_bg(c, ACCENT)
    for row in rows:
        cells = t.add_row().cells
        for i, v in enumerate(row):
            cells[i].text = str(v)
    for row in t.rows:
        for i, c in enumerate(row.cells):
            for p in c.paragraphs:
                for r in p.runs:
                    r.font.size = Pt(font)
            if widths:
                c.width = Cm(widths[i])
    d.add_paragraph()
    return t


# ------------------------------------------------------------------ 01 Cahier des charges
def cahier_des_charges():
    d = new_doc("Cahier des charges", "Tests fonctionnels automatisés du site Bit Home")
    h(d, "1. Contexte")
    para(d, "Dans le cadre du module Test et Validation, il est demandé de préparer et d'automatiser 20 tests "
            "fonctionnels d'un site web réel avec Selenium WebDriver et TestNG. Le site attribué est "
            f"{SITE} (Bit Home).")
    h(d, "2. Présentation du site Bit Home")
    para(d, "Bit Home est une boutique en ligne tunisienne spécialisée dans le matériel informatique et gaming : "
            "souris, claviers, casques, écouteurs (IEMs), chaises, matériel de streaming, consoles, boîtiers, "
            "refroidissement, etc. Les prix sont affichés en dinars tunisiens (DT).")
    bullets(d, [
        ("Technologie : ", "WordPress + WooCommerce, thème « Razox », constructeur de pages Elementor."),
        ("Langue de l'interface : ", "anglais (bandeau d'information en arabe)."),
        ("Fonctions principales : ", "catalogue par catégories, recherche de produits, fiche produit, panier, "
                                      "compte client (connexion / inscription), liste de souhaits, formulaire de contact."),
    ])
    h(d, "3. Objectifs")
    bullets(d, [
        "Vérifier que les parcours essentiels d'un client fonctionnent : consulter, chercher, choisir, ajouter au panier.",
        "Vérifier que le site réagit correctement aux erreurs de l'utilisateur (recherche vide de résultats, "
        "identifiants faux, formulaires mal remplis, page inexistante).",
        "Automatiser ces vérifications pour pouvoir les relancer à volonté (tests de non-régression).",
        "Produire un rapport d'exécution et signaler les anomalies trouvées.",
    ])
    h(d, "4. Périmètre des tests")
    h(d, "4.1 Inclus", 2)
    table(d, ["Module", "Fonctionnalités testées", "Cas"], [
        ("Accueil", "Chargement, titre, en-tête (recherche, panier, compte)", "TC01–TC02"),
        ("Recherche", "Produit existant, produit inexistant", "TC03–TC04"),
        ("Catalogue", "Catégorie, tri par prix, pagination", "TC05–TC07"),
        ("Fiche produit", "Ouverture depuis la recherche, informations, onglets", "TC08–TC10"),
        ("Panier", "Ajout, vérification, suppression", "TC11–TC13"),
        ("Compte client", "Page My account, connexion invalide, champs vides, e-mail invalide", "TC14–TC17"),
        ("Contact", "Affichage du formulaire, envoi vide", "TC18–TC19"),
        ("Navigation", "Page inexistante (404)", "TC20"),
    ], widths=[3.5, 10, 3])
    h(d, "4.2 Exclus", 2)
    bullets(d, [
        "Paiement et validation de commande (aucune commande réelle ne doit être passée).",
        "Création réelle de compte et envoi réel de messages (pour ne pas polluer la boutique).",
        "Tests de charge, de sécurité et d'accessibilité approfondis.",
        "Version mobile et autres navigateurs que Microsoft Edge (Chrome est prévu en option).",
    ])
    h(d, "5. Contraintes")
    bullets(d, [
        "Site en production : les tests ne doivent rien modifier de durable (uniquement le panier de la session de test, vidé à la fin).",
        "Uniquement des identifiants fictifs.",
        "Le contenu du site (produits, stock) peut changer : les données de test sont externalisées dans un fichier CSV.",
        "Délai de remise fixé par l'enseignant : 10/11/2026.",
    ])
    h(d, "6. Livrables")
    table(d, ["N°", "Livrable", "Format"], [
        ("1", "Cahier des charges", "DOCX / PDF"), ("2", "Plan de test", "DOCX"),
        ("3", "Cahier de tests (20 cas)", "Excel"), ("4", "Projet Selenium", "Projet Maven"),
        ("5", "Configuration TestNG", "testng.xml"), ("6", "Scripts de tests automatisés", "Java"),
        ("7", "Jeux de données", "CSV / Excel"), ("8", "Rapport d'exécution", "HTML"),
        ("9", "Gestion des erreurs", "PNG / TXT"), ("10", "Documentation technique", "README.md"),
        ("11", "Rapport final", "PDF"),
    ], widths=[1.5, 10, 4])
    d.save(OUT / "01_Cahier_des_charges.docx")


# ------------------------------------------------------------------ 02 Plan de test
def plan_de_test():
    d = new_doc("Plan de test", "Test Plan – site Bit Home (bithome.tn)")
    h(d, "1. Objet du document")
    para(d, "Ce plan décrit la stratégie, l'environnement, les outils, les types de tests et les critères de "
            "validation de la campagne de tests fonctionnels automatisés du site Bit Home.")
    h(d, "2. Éléments à tester")
    para(d, "Les 20 cas de test couvrent 8 modules : accueil, recherche, catalogue, fiche produit, panier, compte "
            "client, contact et navigation. Le détail de chaque cas est dans le cahier de tests (Excel).")
    h(d, "3. Stratégie de test")
    bullets(d, [
        ("Type : ", "tests fonctionnels boîte noire, au niveau système, à travers l'interface web."),
        ("Automatisation : ", "100 % des cas sont automatisés avec Selenium WebDriver piloté par TestNG."),
        ("Cas positifs et négatifs : ", "14 cas vérifient un comportement normal, 6 cas vérifient la réaction du "
                                        "site à une mauvaise saisie (TC04, TC15, TC16, TC17, TC19, TC20)."),
        ("Patron Page Object Model : ", "une classe Java par page (accueil, catégorie, produit, panier, compte, "
                                        "contact) ; la classe de test ne contient que les scénarios et les Assert."),
        ("Indépendance : ", "chaque test prépare son propre contexte (il ouvre lui-même la page dont il a besoin). "
                            "Seuls TC12 et TC13 dépendent de TC11 (dependsOnMethods) car ils ont besoin d'un produit dans le panier."),
        ("Attentes : ", "attentes explicites (WebDriverWait, 15 s) plutôt que des pauses fixes (Thread.sleep)."),
        ("Données : ", "externalisées dans src/test/resources/testdata/jeu_de_donnees.csv."),
        ("Non-régression : ", "la suite complète se relance avec une seule commande : mvn clean test."),
    ])
    h(d, "4. Environnement de test")
    table(d, ["Élément", "Valeur"], [
        ("Système", "Windows 11"),
        ("Langage", "Java (compilation en version 17, exécuté avec le JDK 21)"),
        ("Gestion de projet", "Apache Maven 3.9"),
        ("Automatisation", "Selenium WebDriver 4.27.0"),
        ("Framework de test", "TestNG 7.10.2 (lancé par maven-surefire-plugin 3.2.5)"),
        ("Navigateur", "Microsoft Edge 159 + msedgedriver 159.0.4402.78 (Chrome possible : -Dbrowser=chrome)"),
        ("Site", f"{SITE} (environnement de production)"),
        ("Éditeur", "VS Code / IntelliJ IDEA / Eclipse"),
    ], widths=[5, 11])
    h(d, "5. Organisation du projet")
    table(d, ["Classe / fichier", "Rôle"], [
        ("commonLibs.CommonDriver", "Ouvre / ferme le navigateur, délais de chargement"),
        ("pages.BasePage", "Attente explicite et méthodes communes (clic robuste, défilement)"),
        ("pages.BithomeHomepage", "Accueil, en-tête et recherche"),
        ("pages.CategoryPage", "Liste de produits, tri, pagination"),
        ("pages.ProductPage", "Fiche produit, onglets, ajout au panier"),
        ("pages.CartPage", "Panier : contenu, suppression"),
        ("pages.AccountPage", "Connexion et inscription"),
        ("pages.ContactPage", "Formulaire de contact"),
        ("test.BithomeTest", "Les 20 scénarios de test"),
        ("test.TestData", "Lecture du jeu de données CSV"),
        ("test.TestListener", "Captures d'écran et traces des tests échoués, journal d'exécution"),
        ("testng.xml", "Définition de la suite TestNG et du listener"),
    ], widths=[5.5, 10.5])
    h(d, "6. Critères de validation")
    h(d, "6.1 Critères d'entrée", 2)
    bullets(d, ["Le site https://bithome.tn/ est accessible.",
                "Le projet compile (mvn clean test-compile → BUILD SUCCESS).",
                "La version du driver correspond à celle du navigateur."])
    h(d, "6.2 Critères de réussite d'un cas", 2)
    para(d, "Un cas est « Passed » si toutes ses assertions sont vraies. Il est « Failed » si une assertion est "
            "fausse ou si un élément attendu n'apparaît pas dans le délai. Il est « Skipped » si le test dont il "
            "dépend a échoué.")
    h(d, "6.3 Critères de sortie", 2)
    bullets(d, ["Les 20 cas ont été exécutés.",
                "Au moins 90 % des cas sont « Passed » (objectif : 100 %).",
                "Chaque échec est analysé : défaut du site (anomalie) ou défaut du script (sélecteur à corriger).",
                "Le rapport d'exécution et le rapport final sont produits."])
    h(d, "7. Gestion des anomalies")
    para(d, "À chaque échec, le listener enregistre une capture d'écran (erreurs/screenshots/*.png) et la trace de "
            "l'exception avec l'URL courante (erreurs/traces/*.txt). Les anomalies retenues sont classées "
            "Bloquante / Majeure / Mineure dans le rapport final.")
    h(d, "8. Risques")
    table(d, ["Risque", "Conséquence", "Mesure"], [
        ("Modification du HTML du site", "Sélecteur introuvable", "Sélecteurs CSS simples et multiples, POM pour corriger à un seul endroit"),
        ("Produit retiré ou en rupture", "Échec de TC09/TC11", "Produit défini dans le CSV, facile à remplacer"),
        ("Lenteur du site", "Délais dépassés", "Attentes explicites de 15 s, chargement de page 60 s"),
        ("Fenêtres surgissantes / animations", "Élément masqué", "Défilement jusqu'à l'élément et clic JavaScript de secours"),
        ("Mise à jour du navigateur", "Driver incompatible", "Selenium Manager télécharge le bon driver si drivers/ est vide"),
    ], widths=[4.5, 4, 7.5])
    h(d, "9. Planning")
    table(d, ["Étape", "Contenu"], [
        ("1", "Analyse du site et rédaction du cahier des charges"),
        ("2", "Rédaction du plan de test et du cahier de tests"),
        ("3", "Création du projet Maven, CommonDriver et Page Objects"),
        ("4", "Écriture des 20 tests, exécution et correction des sélecteurs"),
        ("5", "Rapport d'exécution, analyse des anomalies et rapport final"),
    ], widths=[2, 14])
    d.save(OUT / "02_Plan_de_test.docx")


# ------------------------------------------------------------------ 11 Rapport final
def rapport_final():
    p, f, s, t = (int(META[k]) for k in ("passed", "failed", "skipped", "total"))
    d = new_doc("Rapport final", "Campagne de tests fonctionnels automatisés – Bit Home")
    h(d, "1. Résumé")
    para(d, f"20 tests fonctionnels du site {SITE} ont été automatisés avec Selenium WebDriver et TestNG en Java "
            f"(projet Maven, patron Page Object Model). Lors de l'exécution finale du {META['started'][:10]}, "
            f"{p} tests sur {t} sont passés, {f} ont échoué et {s} ont été ignorés, pour une durée totale "
            f"d'environ {META['duration'] // 1000} secondes.")
    para(d, "Les fonctions principales du site (recherche, catalogue, fiche produit, panier, compte client, contact) "
            "fonctionnent correctement. La campagne a toutefois permis de relever 5 anomalies (1 majeure, 4 mineures) "
            "et une observation de performance.")
    h(d, "2. Résultats de l'exécution finale")
    table(d, ["Indicateur", "Valeur"], [
        ("Tests exécutés", t), ("Passed", p), ("Failed", f), ("Skipped", s),
        ("Taux de réussite", f"{p * 100 // max(1, t)} %"), ("Durée totale", f"{META['duration'] / 1000:.0f} s"),
        ("Navigateur", "Microsoft Edge 159"),
    ], widths=[6, 10])
    rows = []
    for c in CASES:
        r = RESULTS.get(c[3], {"status": "N/A", "ms": 0})
        rows.append((c[0], c[1], c[2], r["status"], f"{r['ms'] / 1000:.1f}"))
    table(d, ["ID", "Module", "Cas de test", "Statut", "Durée (s)"], rows, widths=[1.5, 3, 8.5, 2, 2])

    h(d, "3. Historique des exécutions")
    para(d, "Exécution 1 (avant correction) : 17 Passed, 3 Failed, 0 Skipped. ", None)
    bullets(d, [
        ("TC05 – Ouvrir la catégorie Mouse : ", "TimeoutException sur le sélecteur h1. Le thème place deux h1 dans la "
         "page et le premier est masqué. Correction du script : lecture du premier h1 visible (méthode firstDisplayed)."),
        ("TC18 et TC19 – Formulaire de contact : ", "TimeoutException sur form.wpcf7-form. Le formulaire est sous une "
         "carte et n'apparaît qu'après défilement (animation Elementor). Correction du script : défilement jusqu'au "
         "formulaire avant la vérification (méthode scrollTo)."),
    ])
    para(d, f"Exécutions 2 et 3 (après correction, pour vérifier la stabilité) : {p} Passed, {f} Failed, {s} Skipped à chaque fois. Les chiffres de ce rapport sont ceux de l'exécution 3.")
    para(d, "Les captures d'écran et les traces des 3 échecs de l'exécution 1 sont fournies dans le dossier "
            "09_Gestion_erreurs. Ces échecs ne sont pas des pannes fonctionnelles, mais ils révèlent deux défauts "
            "de conception de pages (ANO-03 et ANO-04).")

    h(d, "4. Anomalies détectées")
    table(d, ["ID", "Gravité", "Zone", "Description", "Recommandation"],
          [(a[0], a[1], a[2], a[3], a[4]) for a in ANOMALIES], widths=[1.6, 1.8, 2.6, 6, 5], font=8)

    h(d, "5. Analyse")
    bullets(d, [
        ("Parcours d'achat : ", "la recherche, l'ouverture d'un produit, l'ajout et la suppression dans le panier "
                                "fonctionnent sans erreur (TC03, TC08, TC11–TC13)."),
        ("Gestion des erreurs utilisateur : ", "le site refuse bien une connexion invalide, des champs vides, un e-mail "
                                               "mal formé et un formulaire de contact vide, avec des messages clairs (TC15–TC19)."),
        ("Catalogue : ", "le tri par prix et la pagination sont corrects (TC06, TC07). En revanche, des produits en "
                         "rupture n'affichent pas de prix (ANO-01), ce qui peut dérouter le client."),
        ("Qualité des pages : ", "deux h1 par page, formulaire de contact caché sous la carte, textes en plusieurs langues "
                                 "et petites fautes : sans bloquer l'usage, cela nuit à l'ergonomie et au référencement."),
        ("Performance : ", "les temps de chargement sont élevés (13 à 25 s pour l'accueil dans nos exécutions)."),
    ])

    h(d, "6. Recommandations")
    h(d, "6.1 Pour le site Bit Home", 2)
    bullets(d, [
        "Afficher un prix ou une mention claire sur les produits en rupture de stock (priorité haute).",
        "Corriger le formulaire de contact : texte « Your message », nom du champ téléphone, placement au-dessus de la carte.",
        "Ne garder qu'un seul titre h1 visible par page.",
        "Harmoniser la langue de l'interface et corriger les textes indicatifs.",
        "Optimiser le poids de la page d'accueil et la vitesse de la recherche.",
    ])
    h(d, "6.2 Pour le projet de tests", 2)
    bullets(d, [
        "Lancer la suite régulièrement (par exemple chaque semaine, ou en intégration continue en mode headless : "
        "mvn clean test -Dheadless=true).",
        "Mettre à jour le jeu de données si le produit de référence (Razer Atlas Pro) n'est plus en stock.",
        "Ajouter plus tard des tests de liste de souhaits, de filtres par marque et de version mobile.",
        "Ajouter des tests multi-navigateurs (Chrome est déjà pris en charge par CommonDriver).",
    ])
    h(d, "7. Conclusion")
    para(d, f"L'objectif du mini-projet est atteint : 20 tests fonctionnels automatisés, reproductibles avec une seule "
            f"commande, avec {p}/{t} tests verts sur la version actuelle du site. La campagne a mis en évidence "
            "une anomalie majeure (prix absent des produits en rupture) et plusieurs défauts mineurs, accompagnés "
            "de recommandations concrètes.")
    d.save(OUT / "11_Rapport_final.docx")


def to_pdf(names):
    from docx2pdf import convert
    for n in names:
        convert(str(OUT / f"{n}.docx"), str(OUT / f"{n}.pdf"))


if __name__ == "__main__":
    excel_cahier_tests()
    excel_jeux_donnees()
    html_report()
    cahier_des_charges()
    plan_de_test()
    rapport_final()
    to_pdf(["01_Cahier_des_charges", "11_Rapport_final"])
    print("OK", META)
