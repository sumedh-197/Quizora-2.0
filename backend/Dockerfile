
FROM php:8.3-apache

RUN apt-get update \
    && apt-get install -y --no-install-recommends ca-certificates \
    && rm -rf /var/lib/apt/lists/*

RUN a2enmod rewrite \
    && docker-php-ext-install pdo_mysql mysqli

ENV APACHE_DOCUMENT_ROOT=/var/www/html

WORKDIR /var/www/html

COPY . /var/www/html/

RUN if [ -f /var/www/html/certs/isrgrootx1.pem ]; then \
        cp /var/www/html/certs/isrgrootx1.pem /etc/ssl/certs/isrgrootx1.pem \
        && chmod 644 /etc/ssl/certs/isrgrootx1.pem; \
    elif [ -f /var/www/html/backend/certs/isrgrootx1.pem ]; then \
        cp /var/www/html/backend/certs/isrgrootx1.pem /etc/ssl/certs/isrgrootx1.pem \
        && chmod 644 /etc/ssl/certs/isrgrootx1.pem; \
    fi

RUN chown -R www-data:www-data /var/www/html

EXPOSE 80
