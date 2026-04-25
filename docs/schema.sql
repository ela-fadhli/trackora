-- Trackora — Original SQL schema (professor's design)
-- Firestore collections mirror this structure.

CREATE TABLE Articles (
    refart      VARCHAR(20) PRIMARY KEY,
    designation VARCHAR(100) NOT NULL,
    prixA       DECIMAL(10,2) NOT NULL,
    prixV       DECIMAL(10,2) NOT NULL,
    codetva     DECIMAL(4,2) NOT NULL,
    categorie   VARCHAR(50),
    qtestk      INT NOT NULL DEFAULT 0
);

CREATE TABLE Clients (
    noclt       VARCHAR(20) PRIMARY KEY,
    nomclt      VARCHAR(50) NOT NULL,
    prenomclt   VARCHAR(50) NOT NULL,
    adrclt      VARCHAR(150),
    villeclt    VARCHAR(50),
    code_postal VARCHAR(10),
    telclt      VARCHAR(20),
    adrmail     VARCHAR(100)
);

CREATE TABLE Postes (
    codeposte VARCHAR(10) PRIMARY KEY,
    libelle   VARCHAR(50) NOT NULL,
    indice    INT NOT NULL
);

CREATE TABLE Personnel (
    idpers      VARCHAR(20) PRIMARY KEY,
    nompers     VARCHAR(50) NOT NULL,
    prenompers  VARCHAR(50) NOT NULL,
    adrpers     VARCHAR(150),
    villepers   VARCHAR(50),
    telpers     VARCHAR(20),
    d_embauche  DATE,
    Login       VARCHAR(50) NOT NULL UNIQUE,
    motP        VARCHAR(100) NOT NULL,
    codeposte   VARCHAR(10),
    FOREIGN KEY (codeposte) REFERENCES Postes(codeposte)
);

CREATE TABLE Commandes (
    nocde     VARCHAR(20) PRIMARY KEY,
    noclt     VARCHAR(20) NOT NULL,
    datecde   DATE NOT NULL,
    etatcde   VARCHAR(30),
    FOREIGN KEY (noclt) REFERENCES Clients(noclt)
);

CREATE TABLE LigCdes (
    nocde   VARCHAR(20),
    refart  VARCHAR(20),
    qtecde  INT NOT NULL,
    PRIMARY KEY (nocde, refart),
    FOREIGN KEY (nocde) REFERENCES Commandes(nocde),
    FOREIGN KEY (refart) REFERENCES Articles(refart)
);

CREATE TABLE LivraisonCom (
    nocde     VARCHAR(20) PRIMARY KEY,
    dateliv   DATE,
    livreur   VARCHAR(20),
    modepay   VARCHAR(30),
    etatliv   VARCHAR(20),
    FOREIGN KEY (nocde) REFERENCES Commandes(nocde),
    FOREIGN KEY (livreur) REFERENCES Personnel(idpers)
);
