package ru.greatbit.whoru.auth;

import javax.xml.namespace.QName;
import jakarta.xml.bind.JAXBElement;
import jakarta.xml.bind.annotation.XmlElementDecl;
import jakarta.xml.bind.annotation.XmlRegistry;


/**
 * This object contains factory methods for each 
 * Java content interface and Java element interface 
 * generated in the ru.greatbit.whoru.auth package. 
 * <p>An ObjectFactory allows you to programmatically 
 * construct new instances of the Java representation 
 * for XML content. The Java representation of XML 
 * content can consist of schema derived interfaces 
 * and classes representing the binding of schema 
 * type definitions, element declarations and model 
 * groups.  Factory methods for each of these are 
 * provided in this class.
 * 
 */
@XmlRegistry
public class ObjectFactory {

    private static final QName _Person_QNAME = new QName("urn:auth.whoru.greatbit.ru", "person");
    private static final QName _Session_QNAME = new QName("urn:auth.whoru.greatbit.ru", "session");
    private static final QName _RedirectResponse_QNAME = new QName("urn:auth.whoru.greatbit.ru", "redirectResponse");

    /**
     * Create a new ObjectFactory that can be used to create new instances of schema derived classes for package: ru.greatbit.whoru.auth
     * 
     */
    public ObjectFactory() {
    }

    /**
     * Create an instance of {@link Person }
     * 
     * @return
     *     the new instance of {@link Person }
     */
    public Person createPerson() {
        return new Person();
    }

    /**
     * Create an instance of {@link BaseSession }
     * 
     * @return
     *     the new instance of {@link BaseSession }
     */
    public BaseSession createBaseSession() {
        return new BaseSession();
    }

    /**
     * Create an instance of {@link RedirectResponse }
     * 
     * @return
     *     the new instance of {@link RedirectResponse }
     */
    public RedirectResponse createRedirectResponse() {
        return new RedirectResponse();
    }

    /**
     * Create an instance of {@link JAXBElement }{@code <}{@link Person }{@code >}
     * 
     * @param value
     *     Java instance representing xml element's value.
     * @return
     *     the new instance of {@link JAXBElement }{@code <}{@link Person }{@code >}
     */
    @XmlElementDecl(namespace = "urn:auth.whoru.greatbit.ru", name = "person")
    public JAXBElement<Person> createPerson(Person value) {
        return new JAXBElement<>(_Person_QNAME, Person.class, null, value);
    }

    /**
     * Create an instance of {@link JAXBElement }{@code <}{@link BaseSession }{@code >}
     * 
     * @param value
     *     Java instance representing xml element's value.
     * @return
     *     the new instance of {@link JAXBElement }{@code <}{@link BaseSession }{@code >}
     */
    @XmlElementDecl(namespace = "urn:auth.whoru.greatbit.ru", name = "session")
    public JAXBElement<BaseSession> createSession(BaseSession value) {
        return new JAXBElement<>(_Session_QNAME, BaseSession.class, null, value);
    }

    /**
     * Create an instance of {@link JAXBElement }{@code <}{@link RedirectResponse }{@code >}
     * 
     * @param value
     *     Java instance representing xml element's value.
     * @return
     *     the new instance of {@link JAXBElement }{@code <}{@link RedirectResponse }{@code >}
     */
    @XmlElementDecl(namespace = "urn:auth.whoru.greatbit.ru", name = "redirectResponse")
    public JAXBElement<RedirectResponse> createRedirectResponse(RedirectResponse value) {
        return new JAXBElement<>(_RedirectResponse_QNAME, RedirectResponse.class, null, value);
    }

}
