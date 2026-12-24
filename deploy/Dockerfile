FROM eclipse-temurin:17-jre

# Install LibreOffice headless + SIL OFL Noto fonts for multilingual Indic PDF shaping
# (English, Telugu, Hindi/Devanagari, Tamil, Kannada, Malayalam) — DEF-020.
RUN apt-get update \
 && apt-get install -y --no-install-recommends \
      libreoffice-writer \
      fonts-noto-core \
      fonts-noto-ui-core \
 && fc-cache -fv \
 && rm -rf /var/lib/apt/lists/*

# Ensure non-root writable HOME for LibreOffice profile isolation.
ENV HOME=/tmp
ENV APP_PDF_LIBREOFFICE_BINARY=/usr/bin/soffice

COPY web/ /web/
COPY app.jar /app.jar
USER 1000:1000
ENTRYPOINT ["java", "-jar", "/app.jar"]
