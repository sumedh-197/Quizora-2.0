
FROM php:8.3-apache

RUN apt-get update \
    && apt-get install -y --no-install-recommends ca-certificates \
    && rm -rf /var/lib/apt/lists/*

COPY certs/isrgrootx1.pem /etc/ssl/certs/isrgrootx1.pem

RUN chmod 644 /etc/ssl/certs/isrgrootx1.pem

RUN a2enmod rewrite \
    && docker-php-ext-install pdo_mysql mysqli

ENV APACHE_DOCUMENT_ROOT=/var/www/html

WORKDIR /var/www/html

COPY . /var/www/html/

RUN chown -R www-data:www-data /var/www/html

EXPOSE 80
