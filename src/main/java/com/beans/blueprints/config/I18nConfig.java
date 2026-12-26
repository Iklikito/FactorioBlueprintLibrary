package com.beans.blueprints.config;

import com.beans.blueprints.i18n.RequestLocaleResolver;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.servlet.LocaleResolver;

import java.util.List;
import java.util.Locale;

@Configuration
public class I18nConfig {

    public static final Locale GEORGIAN = Locale.forLanguageTag("ka");
    public static final Locale ENGLISH = Locale.ENGLISH;

    /** The bean MUST be called "localeResolver" to replace Spring Boot's default one. */
    @Bean
    public LocaleResolver localeResolver() {
        RequestLocaleResolver resolver = new RequestLocaleResolver();
        resolver.setSupportedLocales(List.of(GEORGIAN, ENGLISH));
        resolver.setDefaultLocale(GEORGIAN);
        return resolver;
    }

    /** Lets annotations such as @NotBlank(message = "{validation.notBlank}") use our messages*.properties. */
    @Bean
    @Primary
    public LocalValidatorFactoryBean validator(MessageSource messageSource) {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setValidationMessageSource(messageSource);
        return validator;
    }

    /** Adds an Accept-Language dropdown to every operation in Swagger UI. */
    @Bean
    public OperationCustomizer acceptLanguageHeader() {
        return (operation, handlerMethod) -> {
            StringSchema schema = new StringSchema();
            schema.setEnum(List.of("ka", "en"));
            operation.addParametersItem(new HeaderParameter()
                    .name("Accept-Language")
                    .description("Response language: ka (Georgian, default) or en (English). ?lang=en also works.")
                    .required(false)
                    .schema(schema));
            return operation;
        };
    }
}
