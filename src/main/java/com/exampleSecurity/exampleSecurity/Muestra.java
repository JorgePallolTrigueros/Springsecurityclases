package com.exampleSecurity.exampleSecurity;

import java.util.UUID;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;

// El acceso de demostración solo puede operar sobre una base de ejemplo en memoria.
// Una URL de conexión heredada del entorno no debe redirigirlo a una base externa.
@Configuration(proxyBeanMethods = false)
@Profile("!mysql")
class Muestra {
    @Bean(destroyMethod = "shutdown")
    EmbeddedDatabase demoDataSource() {
        return new EmbeddedDatabaseBuilder().setType(EmbeddedDatabaseType.H2)
                .setName("nebula_" + UUID.randomUUID() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE")
                .setScriptEncoding("UTF-8")
                .addScript("classpath:nebula.sql")
                .addScript("classpath:tripulacion.sql")
                .build();
    }
}
