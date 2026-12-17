package ru.greatbit.whoru.auth;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlSchemaType;
import jakarta.xml.bind.annotation.XmlType;
import org.jvnet.jaxb.lang.CopyStrategy;
import org.jvnet.jaxb.lang.CopyTo;
import org.jvnet.jaxb.lang.Equals;
import org.jvnet.jaxb.lang.EqualsStrategy;
import org.jvnet.jaxb.lang.HashCode;
import org.jvnet.jaxb.lang.HashCodeStrategy;
import org.jvnet.jaxb.lang.JAXBCopyStrategy;
import org.jvnet.jaxb.lang.JAXBEqualsStrategy;
import org.jvnet.jaxb.lang.JAXBHashCodeStrategy;
import org.jvnet.jaxb.lang.JAXBMergeStrategy;
import org.jvnet.jaxb.lang.JAXBToStringStrategy;
import org.jvnet.jaxb.lang.MergeFrom;
import org.jvnet.jaxb.lang.MergeStrategy;
import org.jvnet.jaxb.lang.ToString;
import org.jvnet.jaxb.lang.ToStringStrategy;
import org.jvnet.jaxb.locator.ObjectLocator;
import org.jvnet.jaxb.locator.util.LocatorUtils;


/**
 * <p>Java class for Person complex type</p>.
 * 
 * <p>The following schema fragment specifies the expected content contained within this class.</p>
 * 
 * <pre>{@code
 * <complexType name="Person">
 *   <complexContent>
 *     <restriction base="{http://www.w3.org/2001/XMLSchema}anyType">
 *       <sequence>
 *         <element name="id" type="{http://www.w3.org/2001/XMLSchema}string"/>
 *         <element name="login" type="{http://www.w3.org/2001/XMLSchema}string"/>
 *         <element name="password" type="{http://www.w3.org/2001/XMLSchema}string"/>
 *         <element name="passwordExpirationTime" type="{http://www.w3.org/2001/XMLSchema}long"/>
 *         <element name="firstName" type="{http://www.w3.org/2001/XMLSchema}string"/>
 *         <element name="lastName" type="{http://www.w3.org/2001/XMLSchema}string"/>
 *         <element name="middleName" type="{http://www.w3.org/2001/XMLSchema}string"/>
 *         <element name="prefix" type="{http://www.w3.org/2001/XMLSchema}string"/>
 *         <element name="suffix" type="{http://www.w3.org/2001/XMLSchema}string"/>
 *         <element name="birthDate" type="{http://www.w3.org/2001/XMLSchema}long"/>
 *         <element name="deleted" type="{http://www.w3.org/2001/XMLSchema}boolean"/>
 *         <element name="confirmed" type="{http://www.w3.org/2001/XMLSchema}boolean"/>
 *         <element name="confirmCode" type="{http://www.w3.org/2001/XMLSchema}string"/>
 *         <element name="defaultPassword" type="{http://www.w3.org/2001/XMLSchema}boolean"/>
 *         <element name="token" type="{http://www.w3.org/2001/XMLSchema}string"/>
 *         <element name="gender" type="{urn:auth.whoru.greatbit.ru}Gender"/>
 *         <element name="active" type="{http://www.w3.org/2001/XMLSchema}boolean"/>
 *         <element name="externalIds" type="{http://www.w3.org/2001/XMLSchema}string" maxOccurs="unbounded" minOccurs="0"/>
 *         <element name="roles" type="{http://www.w3.org/2001/XMLSchema}string" maxOccurs="unbounded" minOccurs="0"/>
 *         <element name="groups" type="{http://www.w3.org/2001/XMLSchema}string" maxOccurs="unbounded" minOccurs="0"/>
 *       </sequence>
 *     </restriction>
 *   </complexContent>
 * </complexType>
 * }</pre>
 * 
 * 
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "Person", propOrder = {
    "id",
    "login",
    "password",
    "passwordExpirationTime",
    "firstName",
    "lastName",
    "middleName",
    "prefix",
    "suffix",
    "birthDate",
    "deleted",
    "confirmed",
    "confirmCode",
    "defaultPassword",
    "token",
    "gender",
    "active",
    "externalIds",
    "roles",
    "groups"
})
public class Person implements Serializable, Cloneable, CopyTo, Equals, HashCode, MergeFrom, ToString
{

    private static final long serialVersionUID = 1L;
    @XmlElement(required = true)
    protected String id;
    @XmlElement(required = true)
    protected String login;
    @XmlElement(required = true)
    protected String password;
    protected long passwordExpirationTime;
    @XmlElement(required = true)
    protected String firstName;
    @XmlElement(required = true)
    protected String lastName;
    @XmlElement(required = true)
    protected String middleName;
    @XmlElement(required = true)
    protected String prefix;
    @XmlElement(required = true)
    protected String suffix;
    protected long birthDate;
    protected boolean deleted;
    protected boolean confirmed;
    @XmlElement(required = true)
    protected String confirmCode;
    protected boolean defaultPassword;
    @XmlElement(required = true)
    protected String token;
    @XmlElement(required = true)
    @XmlSchemaType(name = "string")
    protected Gender gender;
    protected boolean active;
    protected List<String> externalIds;
    protected List<String> roles;
    protected List<String> groups;

    /**
     * Default no-arg constructor
     * 
     */
    public Person() {
        super();
    }

    /**
     * Fully-initialising value constructor
     * 
     */
    public Person(final String id, final String login, final String password, final long passwordExpirationTime, final String firstName, final String lastName, final String middleName, final String prefix, final String suffix, final long birthDate, final boolean deleted, final boolean confirmed, final String confirmCode, final boolean defaultPassword, final String token, final Gender gender, final boolean active, final List<String> externalIds, final List<String> roles, final List<String> groups) {
        this.id = id;
        this.login = login;
        this.password = password;
        this.passwordExpirationTime = passwordExpirationTime;
        this.firstName = firstName;
        this.lastName = lastName;
        this.middleName = middleName;
        this.prefix = prefix;
        this.suffix = suffix;
        this.birthDate = birthDate;
        this.deleted = deleted;
        this.confirmed = confirmed;
        this.confirmCode = confirmCode;
        this.defaultPassword = defaultPassword;
        this.token = token;
        this.gender = gender;
        this.active = active;
        this.externalIds = externalIds;
        this.roles = roles;
        this.groups = groups;
    }

    /**
     * Gets the value of the id property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getId() {
        return id;
    }

    /**
     * Sets the value of the id property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setId(String value) {
        this.id = value;
    }

    /**
     * Gets the value of the login property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getLogin() {
        return login;
    }

    /**
     * Sets the value of the login property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setLogin(String value) {
        this.login = value;
    }

    /**
     * Gets the value of the password property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getPassword() {
        return password;
    }

    /**
     * Sets the value of the password property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setPassword(String value) {
        this.password = value;
    }

    /**
     * Gets the value of the passwordExpirationTime property.
     * 
     */
    public long getPasswordExpirationTime() {
        return passwordExpirationTime;
    }

    /**
     * Sets the value of the passwordExpirationTime property.
     * 
     */
    public void setPasswordExpirationTime(long value) {
        this.passwordExpirationTime = value;
    }

    /**
     * Gets the value of the firstName property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getFirstName() {
        return firstName;
    }

    /**
     * Sets the value of the firstName property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setFirstName(String value) {
        this.firstName = value;
    }

    /**
     * Gets the value of the lastName property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getLastName() {
        return lastName;
    }

    /**
     * Sets the value of the lastName property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setLastName(String value) {
        this.lastName = value;
    }

    /**
     * Gets the value of the middleName property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getMiddleName() {
        return middleName;
    }

    /**
     * Sets the value of the middleName property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setMiddleName(String value) {
        this.middleName = value;
    }

    /**
     * Gets the value of the prefix property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getPrefix() {
        return prefix;
    }

    /**
     * Sets the value of the prefix property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setPrefix(String value) {
        this.prefix = value;
    }

    /**
     * Gets the value of the suffix property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getSuffix() {
        return suffix;
    }

    /**
     * Sets the value of the suffix property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setSuffix(String value) {
        this.suffix = value;
    }

    /**
     * Gets the value of the birthDate property.
     * 
     */
    public long getBirthDate() {
        return birthDate;
    }

    /**
     * Sets the value of the birthDate property.
     * 
     */
    public void setBirthDate(long value) {
        this.birthDate = value;
    }

    /**
     * Gets the value of the deleted property.
     * 
     */
    public boolean isDeleted() {
        return deleted;
    }

    /**
     * Sets the value of the deleted property.
     * 
     */
    public void setDeleted(boolean value) {
        this.deleted = value;
    }

    /**
     * Gets the value of the confirmed property.
     * 
     */
    public boolean isConfirmed() {
        return confirmed;
    }

    /**
     * Sets the value of the confirmed property.
     * 
     */
    public void setConfirmed(boolean value) {
        this.confirmed = value;
    }

    /**
     * Gets the value of the confirmCode property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getConfirmCode() {
        return confirmCode;
    }

    /**
     * Sets the value of the confirmCode property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setConfirmCode(String value) {
        this.confirmCode = value;
    }

    /**
     * Gets the value of the defaultPassword property.
     * 
     */
    public boolean isDefaultPassword() {
        return defaultPassword;
    }

    /**
     * Sets the value of the defaultPassword property.
     * 
     */
    public void setDefaultPassword(boolean value) {
        this.defaultPassword = value;
    }

    /**
     * Gets the value of the token property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getToken() {
        return token;
    }

    /**
     * Sets the value of the token property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setToken(String value) {
        this.token = value;
    }

    /**
     * Gets the value of the gender property.
     * 
     * @return
     *     possible object is
     *     {@link Gender }
     *     
     */
    public Gender getGender() {
        return gender;
    }

    /**
     * Sets the value of the gender property.
     * 
     * @param value
     *     allowed object is
     *     {@link Gender }
     *     
     */
    public void setGender(Gender value) {
        this.gender = value;
    }

    /**
     * Gets the value of the active property.
     * 
     */
    public boolean isActive() {
        return active;
    }

    /**
     * Sets the value of the active property.
     * 
     */
    public void setActive(boolean value) {
        this.active = value;
    }

    /**
     * Gets the value of the externalIds property.
     * 
     * <p>This accessor method returns a reference to the live list,
     * not a snapshot. Therefore, any modification you make to the
     * returned list will be present inside the Jakarta XML Binding object.
     * This is why there is not a {@code set} method for the externalIds property.</p>
     * 
     * <p>
     * For example, to add a new item, do as follows:
     * </p>
     * <pre>
     * getExternalIds().add(newItem);
     * </pre>
     * 
     * 
     * <p>
     * Objects of the following type(s) are allowed in the list
     * {@link String }
     * </p>
     * 
     * 
     * @return
     *     The value of the externalIds property.
     */
    public List<String> getExternalIds() {
        if (externalIds == null) {
            externalIds = new ArrayList<>();
        }
        return this.externalIds;
    }

    /**
     * Gets the value of the roles property.
     * 
     * <p>This accessor method returns a reference to the live list,
     * not a snapshot. Therefore, any modification you make to the
     * returned list will be present inside the Jakarta XML Binding object.
     * This is why there is not a {@code set} method for the roles property.</p>
     * 
     * <p>
     * For example, to add a new item, do as follows:
     * </p>
     * <pre>
     * getRoles().add(newItem);
     * </pre>
     * 
     * 
     * <p>
     * Objects of the following type(s) are allowed in the list
     * {@link String }
     * </p>
     * 
     * 
     * @return
     *     The value of the roles property.
     */
    public List<String> getRoles() {
        if (roles == null) {
            roles = new ArrayList<>();
        }
        return this.roles;
    }

    /**
     * Gets the value of the groups property.
     * 
     * <p>This accessor method returns a reference to the live list,
     * not a snapshot. Therefore, any modification you make to the
     * returned list will be present inside the Jakarta XML Binding object.
     * This is why there is not a {@code set} method for the groups property.</p>
     * 
     * <p>
     * For example, to add a new item, do as follows:
     * </p>
     * <pre>
     * getGroups().add(newItem);
     * </pre>
     * 
     * 
     * <p>
     * Objects of the following type(s) are allowed in the list
     * {@link String }
     * </p>
     * 
     * 
     * @return
     *     The value of the groups property.
     */
    public List<String> getGroups() {
        if (groups == null) {
            groups = new ArrayList<>();
        }
        return this.groups;
    }

    @Override
    public Object clone() {
        return copyTo(createNewInstance());
    }

    @Override
    public Object copyTo(Object target) {
        final CopyStrategy strategy = JAXBCopyStrategy.getInstance();
        return copyTo(null, target, strategy);
    }

    @Override
    public Object copyTo(ObjectLocator locator, Object target, CopyStrategy strategy) {
        final Object draftCopy = ((target == null)?createNewInstance():target);
        if (draftCopy instanceof Person) {
            final Person copy = ((Person) draftCopy);
            {
                Boolean idShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, (this.id!= null));
                if (idShouldBeCopiedAndSet == Boolean.TRUE) {
                    String sourceId;
                    sourceId = this.getId();
                    String copyId = ((String) strategy.copy(LocatorUtils.property(locator, "id", sourceId), sourceId, (this.id!= null)));
                    copy.setId(copyId);
                } else {
                    if (idShouldBeCopiedAndSet == Boolean.FALSE) {
                        copy.id = null;
                    }
                }
            }
            {
                Boolean loginShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, (this.login!= null));
                if (loginShouldBeCopiedAndSet == Boolean.TRUE) {
                    String sourceLogin;
                    sourceLogin = this.getLogin();
                    String copyLogin = ((String) strategy.copy(LocatorUtils.property(locator, "login", sourceLogin), sourceLogin, (this.login!= null)));
                    copy.setLogin(copyLogin);
                } else {
                    if (loginShouldBeCopiedAndSet == Boolean.FALSE) {
                        copy.login = null;
                    }
                }
            }
            {
                Boolean passwordShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, (this.password!= null));
                if (passwordShouldBeCopiedAndSet == Boolean.TRUE) {
                    String sourcePassword;
                    sourcePassword = this.getPassword();
                    String copyPassword = ((String) strategy.copy(LocatorUtils.property(locator, "password", sourcePassword), sourcePassword, (this.password!= null)));
                    copy.setPassword(copyPassword);
                } else {
                    if (passwordShouldBeCopiedAndSet == Boolean.FALSE) {
                        copy.password = null;
                    }
                }
            }
            {
                Boolean passwordExpirationTimeShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, true);
                if (passwordExpirationTimeShouldBeCopiedAndSet == Boolean.TRUE) {
                    long sourcePasswordExpirationTime;
                    sourcePasswordExpirationTime = this.getPasswordExpirationTime();
                    long copyPasswordExpirationTime = strategy.copy(LocatorUtils.property(locator, "passwordExpirationTime", sourcePasswordExpirationTime), sourcePasswordExpirationTime, true);
                    copy.setPasswordExpirationTime(copyPasswordExpirationTime);
                } else {
                    if (passwordExpirationTimeShouldBeCopiedAndSet == Boolean.FALSE) {
                    }
                }
            }
            {
                Boolean firstNameShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, (this.firstName!= null));
                if (firstNameShouldBeCopiedAndSet == Boolean.TRUE) {
                    String sourceFirstName;
                    sourceFirstName = this.getFirstName();
                    String copyFirstName = ((String) strategy.copy(LocatorUtils.property(locator, "firstName", sourceFirstName), sourceFirstName, (this.firstName!= null)));
                    copy.setFirstName(copyFirstName);
                } else {
                    if (firstNameShouldBeCopiedAndSet == Boolean.FALSE) {
                        copy.firstName = null;
                    }
                }
            }
            {
                Boolean lastNameShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, (this.lastName!= null));
                if (lastNameShouldBeCopiedAndSet == Boolean.TRUE) {
                    String sourceLastName;
                    sourceLastName = this.getLastName();
                    String copyLastName = ((String) strategy.copy(LocatorUtils.property(locator, "lastName", sourceLastName), sourceLastName, (this.lastName!= null)));
                    copy.setLastName(copyLastName);
                } else {
                    if (lastNameShouldBeCopiedAndSet == Boolean.FALSE) {
                        copy.lastName = null;
                    }
                }
            }
            {
                Boolean middleNameShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, (this.middleName!= null));
                if (middleNameShouldBeCopiedAndSet == Boolean.TRUE) {
                    String sourceMiddleName;
                    sourceMiddleName = this.getMiddleName();
                    String copyMiddleName = ((String) strategy.copy(LocatorUtils.property(locator, "middleName", sourceMiddleName), sourceMiddleName, (this.middleName!= null)));
                    copy.setMiddleName(copyMiddleName);
                } else {
                    if (middleNameShouldBeCopiedAndSet == Boolean.FALSE) {
                        copy.middleName = null;
                    }
                }
            }
            {
                Boolean prefixShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, (this.prefix!= null));
                if (prefixShouldBeCopiedAndSet == Boolean.TRUE) {
                    String sourcePrefix;
                    sourcePrefix = this.getPrefix();
                    String copyPrefix = ((String) strategy.copy(LocatorUtils.property(locator, "prefix", sourcePrefix), sourcePrefix, (this.prefix!= null)));
                    copy.setPrefix(copyPrefix);
                } else {
                    if (prefixShouldBeCopiedAndSet == Boolean.FALSE) {
                        copy.prefix = null;
                    }
                }
            }
            {
                Boolean suffixShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, (this.suffix!= null));
                if (suffixShouldBeCopiedAndSet == Boolean.TRUE) {
                    String sourceSuffix;
                    sourceSuffix = this.getSuffix();
                    String copySuffix = ((String) strategy.copy(LocatorUtils.property(locator, "suffix", sourceSuffix), sourceSuffix, (this.suffix!= null)));
                    copy.setSuffix(copySuffix);
                } else {
                    if (suffixShouldBeCopiedAndSet == Boolean.FALSE) {
                        copy.suffix = null;
                    }
                }
            }
            {
                Boolean birthDateShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, true);
                if (birthDateShouldBeCopiedAndSet == Boolean.TRUE) {
                    long sourceBirthDate;
                    sourceBirthDate = this.getBirthDate();
                    long copyBirthDate = strategy.copy(LocatorUtils.property(locator, "birthDate", sourceBirthDate), sourceBirthDate, true);
                    copy.setBirthDate(copyBirthDate);
                } else {
                    if (birthDateShouldBeCopiedAndSet == Boolean.FALSE) {
                    }
                }
            }
            {
                Boolean deletedShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, true);
                if (deletedShouldBeCopiedAndSet == Boolean.TRUE) {
                    boolean sourceDeleted;
                    sourceDeleted = this.isDeleted();
                    boolean copyDeleted = strategy.copy(LocatorUtils.property(locator, "deleted", sourceDeleted), sourceDeleted, true);
                    copy.setDeleted(copyDeleted);
                } else {
                    if (deletedShouldBeCopiedAndSet == Boolean.FALSE) {
                    }
                }
            }
            {
                Boolean confirmedShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, true);
                if (confirmedShouldBeCopiedAndSet == Boolean.TRUE) {
                    boolean sourceConfirmed;
                    sourceConfirmed = this.isConfirmed();
                    boolean copyConfirmed = strategy.copy(LocatorUtils.property(locator, "confirmed", sourceConfirmed), sourceConfirmed, true);
                    copy.setConfirmed(copyConfirmed);
                } else {
                    if (confirmedShouldBeCopiedAndSet == Boolean.FALSE) {
                    }
                }
            }
            {
                Boolean confirmCodeShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, (this.confirmCode!= null));
                if (confirmCodeShouldBeCopiedAndSet == Boolean.TRUE) {
                    String sourceConfirmCode;
                    sourceConfirmCode = this.getConfirmCode();
                    String copyConfirmCode = ((String) strategy.copy(LocatorUtils.property(locator, "confirmCode", sourceConfirmCode), sourceConfirmCode, (this.confirmCode!= null)));
                    copy.setConfirmCode(copyConfirmCode);
                } else {
                    if (confirmCodeShouldBeCopiedAndSet == Boolean.FALSE) {
                        copy.confirmCode = null;
                    }
                }
            }
            {
                Boolean defaultPasswordShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, true);
                if (defaultPasswordShouldBeCopiedAndSet == Boolean.TRUE) {
                    boolean sourceDefaultPassword;
                    sourceDefaultPassword = this.isDefaultPassword();
                    boolean copyDefaultPassword = strategy.copy(LocatorUtils.property(locator, "defaultPassword", sourceDefaultPassword), sourceDefaultPassword, true);
                    copy.setDefaultPassword(copyDefaultPassword);
                } else {
                    if (defaultPasswordShouldBeCopiedAndSet == Boolean.FALSE) {
                    }
                }
            }
            {
                Boolean tokenShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, (this.token!= null));
                if (tokenShouldBeCopiedAndSet == Boolean.TRUE) {
                    String sourceToken;
                    sourceToken = this.getToken();
                    String copyToken = ((String) strategy.copy(LocatorUtils.property(locator, "token", sourceToken), sourceToken, (this.token!= null)));
                    copy.setToken(copyToken);
                } else {
                    if (tokenShouldBeCopiedAndSet == Boolean.FALSE) {
                        copy.token = null;
                    }
                }
            }
            {
                Boolean genderShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, (this.gender!= null));
                if (genderShouldBeCopiedAndSet == Boolean.TRUE) {
                    Gender sourceGender;
                    sourceGender = this.getGender();
                    Gender copyGender = ((Gender) strategy.copy(LocatorUtils.property(locator, "gender", sourceGender), sourceGender, (this.gender!= null)));
                    copy.setGender(copyGender);
                } else {
                    if (genderShouldBeCopiedAndSet == Boolean.FALSE) {
                        copy.gender = null;
                    }
                }
            }
            {
                Boolean activeShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, true);
                if (activeShouldBeCopiedAndSet == Boolean.TRUE) {
                    boolean sourceActive;
                    sourceActive = this.isActive();
                    boolean copyActive = strategy.copy(LocatorUtils.property(locator, "active", sourceActive), sourceActive, true);
                    copy.setActive(copyActive);
                } else {
                    if (activeShouldBeCopiedAndSet == Boolean.FALSE) {
                    }
                }
            }
            {
                Boolean externalIdsShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, ((this.externalIds!= null)&&(!this.externalIds.isEmpty())));
                if (externalIdsShouldBeCopiedAndSet == Boolean.TRUE) {
                    List<String> sourceExternalIds;
                    sourceExternalIds = (((this.externalIds!= null)&&(!this.externalIds.isEmpty()))?this.getExternalIds():null);
                    @SuppressWarnings("unchecked")
                    List<String> copyExternalIds = ((List<String> ) strategy.copy(LocatorUtils.property(locator, "externalIds", sourceExternalIds), sourceExternalIds, ((this.externalIds!= null)&&(!this.externalIds.isEmpty()))));
                    copy.externalIds = null;
                    if (copyExternalIds!= null) {
                        List<String> uniqueExternalIdsl = copy.getExternalIds();
                        uniqueExternalIdsl.addAll(copyExternalIds);
                    }
                } else {
                    if (externalIdsShouldBeCopiedAndSet == Boolean.FALSE) {
                        copy.externalIds = null;
                    }
                }
            }
            {
                Boolean rolesShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, ((this.roles!= null)&&(!this.roles.isEmpty())));
                if (rolesShouldBeCopiedAndSet == Boolean.TRUE) {
                    List<String> sourceRoles;
                    sourceRoles = (((this.roles!= null)&&(!this.roles.isEmpty()))?this.getRoles():null);
                    @SuppressWarnings("unchecked")
                    List<String> copyRoles = ((List<String> ) strategy.copy(LocatorUtils.property(locator, "roles", sourceRoles), sourceRoles, ((this.roles!= null)&&(!this.roles.isEmpty()))));
                    copy.roles = null;
                    if (copyRoles!= null) {
                        List<String> uniqueRolesl = copy.getRoles();
                        uniqueRolesl.addAll(copyRoles);
                    }
                } else {
                    if (rolesShouldBeCopiedAndSet == Boolean.FALSE) {
                        copy.roles = null;
                    }
                }
            }
            {
                Boolean groupsShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, ((this.groups!= null)&&(!this.groups.isEmpty())));
                if (groupsShouldBeCopiedAndSet == Boolean.TRUE) {
                    List<String> sourceGroups;
                    sourceGroups = (((this.groups!= null)&&(!this.groups.isEmpty()))?this.getGroups():null);
                    @SuppressWarnings("unchecked")
                    List<String> copyGroups = ((List<String> ) strategy.copy(LocatorUtils.property(locator, "groups", sourceGroups), sourceGroups, ((this.groups!= null)&&(!this.groups.isEmpty()))));
                    copy.groups = null;
                    if (copyGroups!= null) {
                        List<String> uniqueGroupsl = copy.getGroups();
                        uniqueGroupsl.addAll(copyGroups);
                    }
                } else {
                    if (groupsShouldBeCopiedAndSet == Boolean.FALSE) {
                        copy.groups = null;
                    }
                }
            }
        }
        return draftCopy;
    }

    @Override
    public Object createNewInstance() {
        return new Person();
    }

    @Override
    public boolean equals(ObjectLocator thisLocator, ObjectLocator thatLocator, Object object, EqualsStrategy strategy) {
        if ((object == null)||(this.getClass()!= object.getClass())) {
            return false;
        }
        if (this == object) {
            return true;
        }
        final Person that = ((Person) object);
        {
            String lhsId;
            lhsId = this.getId();
            String rhsId;
            rhsId = that.getId();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "id", lhsId), LocatorUtils.property(thatLocator, "id", rhsId), lhsId, rhsId, (this.id!= null), (that.id!= null))) {
                return false;
            }
        }
        {
            String lhsLogin;
            lhsLogin = this.getLogin();
            String rhsLogin;
            rhsLogin = that.getLogin();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "login", lhsLogin), LocatorUtils.property(thatLocator, "login", rhsLogin), lhsLogin, rhsLogin, (this.login!= null), (that.login!= null))) {
                return false;
            }
        }
        {
            String lhsPassword;
            lhsPassword = this.getPassword();
            String rhsPassword;
            rhsPassword = that.getPassword();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "password", lhsPassword), LocatorUtils.property(thatLocator, "password", rhsPassword), lhsPassword, rhsPassword, (this.password!= null), (that.password!= null))) {
                return false;
            }
        }
        {
            long lhsPasswordExpirationTime;
            lhsPasswordExpirationTime = this.getPasswordExpirationTime();
            long rhsPasswordExpirationTime;
            rhsPasswordExpirationTime = that.getPasswordExpirationTime();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "passwordExpirationTime", lhsPasswordExpirationTime), LocatorUtils.property(thatLocator, "passwordExpirationTime", rhsPasswordExpirationTime), lhsPasswordExpirationTime, rhsPasswordExpirationTime, true, true)) {
                return false;
            }
        }
        {
            String lhsFirstName;
            lhsFirstName = this.getFirstName();
            String rhsFirstName;
            rhsFirstName = that.getFirstName();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "firstName", lhsFirstName), LocatorUtils.property(thatLocator, "firstName", rhsFirstName), lhsFirstName, rhsFirstName, (this.firstName!= null), (that.firstName!= null))) {
                return false;
            }
        }
        {
            String lhsLastName;
            lhsLastName = this.getLastName();
            String rhsLastName;
            rhsLastName = that.getLastName();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "lastName", lhsLastName), LocatorUtils.property(thatLocator, "lastName", rhsLastName), lhsLastName, rhsLastName, (this.lastName!= null), (that.lastName!= null))) {
                return false;
            }
        }
        {
            String lhsMiddleName;
            lhsMiddleName = this.getMiddleName();
            String rhsMiddleName;
            rhsMiddleName = that.getMiddleName();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "middleName", lhsMiddleName), LocatorUtils.property(thatLocator, "middleName", rhsMiddleName), lhsMiddleName, rhsMiddleName, (this.middleName!= null), (that.middleName!= null))) {
                return false;
            }
        }
        {
            String lhsPrefix;
            lhsPrefix = this.getPrefix();
            String rhsPrefix;
            rhsPrefix = that.getPrefix();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "prefix", lhsPrefix), LocatorUtils.property(thatLocator, "prefix", rhsPrefix), lhsPrefix, rhsPrefix, (this.prefix!= null), (that.prefix!= null))) {
                return false;
            }
        }
        {
            String lhsSuffix;
            lhsSuffix = this.getSuffix();
            String rhsSuffix;
            rhsSuffix = that.getSuffix();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "suffix", lhsSuffix), LocatorUtils.property(thatLocator, "suffix", rhsSuffix), lhsSuffix, rhsSuffix, (this.suffix!= null), (that.suffix!= null))) {
                return false;
            }
        }
        {
            long lhsBirthDate;
            lhsBirthDate = this.getBirthDate();
            long rhsBirthDate;
            rhsBirthDate = that.getBirthDate();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "birthDate", lhsBirthDate), LocatorUtils.property(thatLocator, "birthDate", rhsBirthDate), lhsBirthDate, rhsBirthDate, true, true)) {
                return false;
            }
        }
        {
            boolean lhsDeleted;
            lhsDeleted = this.isDeleted();
            boolean rhsDeleted;
            rhsDeleted = that.isDeleted();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "deleted", lhsDeleted), LocatorUtils.property(thatLocator, "deleted", rhsDeleted), lhsDeleted, rhsDeleted, true, true)) {
                return false;
            }
        }
        {
            boolean lhsConfirmed;
            lhsConfirmed = this.isConfirmed();
            boolean rhsConfirmed;
            rhsConfirmed = that.isConfirmed();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "confirmed", lhsConfirmed), LocatorUtils.property(thatLocator, "confirmed", rhsConfirmed), lhsConfirmed, rhsConfirmed, true, true)) {
                return false;
            }
        }
        {
            String lhsConfirmCode;
            lhsConfirmCode = this.getConfirmCode();
            String rhsConfirmCode;
            rhsConfirmCode = that.getConfirmCode();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "confirmCode", lhsConfirmCode), LocatorUtils.property(thatLocator, "confirmCode", rhsConfirmCode), lhsConfirmCode, rhsConfirmCode, (this.confirmCode!= null), (that.confirmCode!= null))) {
                return false;
            }
        }
        {
            boolean lhsDefaultPassword;
            lhsDefaultPassword = this.isDefaultPassword();
            boolean rhsDefaultPassword;
            rhsDefaultPassword = that.isDefaultPassword();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "defaultPassword", lhsDefaultPassword), LocatorUtils.property(thatLocator, "defaultPassword", rhsDefaultPassword), lhsDefaultPassword, rhsDefaultPassword, true, true)) {
                return false;
            }
        }
        {
            String lhsToken;
            lhsToken = this.getToken();
            String rhsToken;
            rhsToken = that.getToken();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "token", lhsToken), LocatorUtils.property(thatLocator, "token", rhsToken), lhsToken, rhsToken, (this.token!= null), (that.token!= null))) {
                return false;
            }
        }
        {
            Gender lhsGender;
            lhsGender = this.getGender();
            Gender rhsGender;
            rhsGender = that.getGender();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "gender", lhsGender), LocatorUtils.property(thatLocator, "gender", rhsGender), lhsGender, rhsGender, (this.gender!= null), (that.gender!= null))) {
                return false;
            }
        }
        {
            boolean lhsActive;
            lhsActive = this.isActive();
            boolean rhsActive;
            rhsActive = that.isActive();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "active", lhsActive), LocatorUtils.property(thatLocator, "active", rhsActive), lhsActive, rhsActive, true, true)) {
                return false;
            }
        }
        {
            List<String> lhsExternalIds;
            lhsExternalIds = (((this.externalIds!= null)&&(!this.externalIds.isEmpty()))?this.getExternalIds():null);
            List<String> rhsExternalIds;
            rhsExternalIds = (((that.externalIds!= null)&&(!that.externalIds.isEmpty()))?that.getExternalIds():null);
            if (!strategy.equals(LocatorUtils.property(thisLocator, "externalIds", lhsExternalIds), LocatorUtils.property(thatLocator, "externalIds", rhsExternalIds), lhsExternalIds, rhsExternalIds, ((this.externalIds!= null)&&(!this.externalIds.isEmpty())), ((that.externalIds!= null)&&(!that.externalIds.isEmpty())))) {
                return false;
            }
        }
        {
            List<String> lhsRoles;
            lhsRoles = (((this.roles!= null)&&(!this.roles.isEmpty()))?this.getRoles():null);
            List<String> rhsRoles;
            rhsRoles = (((that.roles!= null)&&(!that.roles.isEmpty()))?that.getRoles():null);
            if (!strategy.equals(LocatorUtils.property(thisLocator, "roles", lhsRoles), LocatorUtils.property(thatLocator, "roles", rhsRoles), lhsRoles, rhsRoles, ((this.roles!= null)&&(!this.roles.isEmpty())), ((that.roles!= null)&&(!that.roles.isEmpty())))) {
                return false;
            }
        }
        {
            List<String> lhsGroups;
            lhsGroups = (((this.groups!= null)&&(!this.groups.isEmpty()))?this.getGroups():null);
            List<String> rhsGroups;
            rhsGroups = (((that.groups!= null)&&(!that.groups.isEmpty()))?that.getGroups():null);
            if (!strategy.equals(LocatorUtils.property(thisLocator, "groups", lhsGroups), LocatorUtils.property(thatLocator, "groups", rhsGroups), lhsGroups, rhsGroups, ((this.groups!= null)&&(!this.groups.isEmpty())), ((that.groups!= null)&&(!that.groups.isEmpty())))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean equals(Object object) {
        final EqualsStrategy strategy = JAXBEqualsStrategy.getInstance();
        return equals(null, null, object, strategy);
    }

    @Override
    public String toString() {
        final ToStringStrategy strategy = JAXBToStringStrategy.getInstance();
        final StringBuilder buffer = new StringBuilder();
        append(null, buffer, strategy);
        return buffer.toString();
    }

    @Override
    public StringBuilder append(ObjectLocator locator, StringBuilder buffer, ToStringStrategy strategy) {
        strategy.appendStart(locator, this, buffer);
        appendFields(locator, buffer, strategy);
        strategy.appendEnd(locator, this, buffer);
        return buffer;
    }

    @Override
    public StringBuilder appendFields(ObjectLocator locator, StringBuilder buffer, ToStringStrategy strategy) {
        {
            String theId;
            theId = this.getId();
            strategy.appendField(locator, this, "id", buffer, theId, (this.id!= null));
        }
        {
            String theLogin;
            theLogin = this.getLogin();
            strategy.appendField(locator, this, "login", buffer, theLogin, (this.login!= null));
        }
        {
            String thePassword;
            thePassword = this.getPassword();
            strategy.appendField(locator, this, "password", buffer, thePassword, (this.password!= null));
        }
        {
            long thePasswordExpirationTime;
            thePasswordExpirationTime = this.getPasswordExpirationTime();
            strategy.appendField(locator, this, "passwordExpirationTime", buffer, thePasswordExpirationTime, true);
        }
        {
            String theFirstName;
            theFirstName = this.getFirstName();
            strategy.appendField(locator, this, "firstName", buffer, theFirstName, (this.firstName!= null));
        }
        {
            String theLastName;
            theLastName = this.getLastName();
            strategy.appendField(locator, this, "lastName", buffer, theLastName, (this.lastName!= null));
        }
        {
            String theMiddleName;
            theMiddleName = this.getMiddleName();
            strategy.appendField(locator, this, "middleName", buffer, theMiddleName, (this.middleName!= null));
        }
        {
            String thePrefix;
            thePrefix = this.getPrefix();
            strategy.appendField(locator, this, "prefix", buffer, thePrefix, (this.prefix!= null));
        }
        {
            String theSuffix;
            theSuffix = this.getSuffix();
            strategy.appendField(locator, this, "suffix", buffer, theSuffix, (this.suffix!= null));
        }
        {
            long theBirthDate;
            theBirthDate = this.getBirthDate();
            strategy.appendField(locator, this, "birthDate", buffer, theBirthDate, true);
        }
        {
            boolean theDeleted;
            theDeleted = this.isDeleted();
            strategy.appendField(locator, this, "deleted", buffer, theDeleted, true);
        }
        {
            boolean theConfirmed;
            theConfirmed = this.isConfirmed();
            strategy.appendField(locator, this, "confirmed", buffer, theConfirmed, true);
        }
        {
            String theConfirmCode;
            theConfirmCode = this.getConfirmCode();
            strategy.appendField(locator, this, "confirmCode", buffer, theConfirmCode, (this.confirmCode!= null));
        }
        {
            boolean theDefaultPassword;
            theDefaultPassword = this.isDefaultPassword();
            strategy.appendField(locator, this, "defaultPassword", buffer, theDefaultPassword, true);
        }
        {
            String theToken;
            theToken = this.getToken();
            strategy.appendField(locator, this, "token", buffer, theToken, (this.token!= null));
        }
        {
            Gender theGender;
            theGender = this.getGender();
            strategy.appendField(locator, this, "gender", buffer, theGender, (this.gender!= null));
        }
        {
            boolean theActive;
            theActive = this.isActive();
            strategy.appendField(locator, this, "active", buffer, theActive, true);
        }
        {
            List<String> theExternalIds;
            theExternalIds = (((this.externalIds!= null)&&(!this.externalIds.isEmpty()))?this.getExternalIds():null);
            strategy.appendField(locator, this, "externalIds", buffer, theExternalIds, ((this.externalIds!= null)&&(!this.externalIds.isEmpty())));
        }
        {
            List<String> theRoles;
            theRoles = (((this.roles!= null)&&(!this.roles.isEmpty()))?this.getRoles():null);
            strategy.appendField(locator, this, "roles", buffer, theRoles, ((this.roles!= null)&&(!this.roles.isEmpty())));
        }
        {
            List<String> theGroups;
            theGroups = (((this.groups!= null)&&(!this.groups.isEmpty()))?this.getGroups():null);
            strategy.appendField(locator, this, "groups", buffer, theGroups, ((this.groups!= null)&&(!this.groups.isEmpty())));
        }
        return buffer;
    }

    @Override
    public int hashCode(ObjectLocator locator, HashCodeStrategy strategy) {
        int currentHashCode = 1;
        {
            String theId;
            theId = this.getId();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "id", theId), currentHashCode, theId, (this.id!= null));
        }
        {
            String theLogin;
            theLogin = this.getLogin();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "login", theLogin), currentHashCode, theLogin, (this.login!= null));
        }
        {
            String thePassword;
            thePassword = this.getPassword();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "password", thePassword), currentHashCode, thePassword, (this.password!= null));
        }
        {
            long thePasswordExpirationTime;
            thePasswordExpirationTime = this.getPasswordExpirationTime();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "passwordExpirationTime", thePasswordExpirationTime), currentHashCode, thePasswordExpirationTime, true);
        }
        {
            String theFirstName;
            theFirstName = this.getFirstName();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "firstName", theFirstName), currentHashCode, theFirstName, (this.firstName!= null));
        }
        {
            String theLastName;
            theLastName = this.getLastName();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "lastName", theLastName), currentHashCode, theLastName, (this.lastName!= null));
        }
        {
            String theMiddleName;
            theMiddleName = this.getMiddleName();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "middleName", theMiddleName), currentHashCode, theMiddleName, (this.middleName!= null));
        }
        {
            String thePrefix;
            thePrefix = this.getPrefix();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "prefix", thePrefix), currentHashCode, thePrefix, (this.prefix!= null));
        }
        {
            String theSuffix;
            theSuffix = this.getSuffix();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "suffix", theSuffix), currentHashCode, theSuffix, (this.suffix!= null));
        }
        {
            long theBirthDate;
            theBirthDate = this.getBirthDate();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "birthDate", theBirthDate), currentHashCode, theBirthDate, true);
        }
        {
            boolean theDeleted;
            theDeleted = this.isDeleted();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "deleted", theDeleted), currentHashCode, theDeleted, true);
        }
        {
            boolean theConfirmed;
            theConfirmed = this.isConfirmed();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "confirmed", theConfirmed), currentHashCode, theConfirmed, true);
        }
        {
            String theConfirmCode;
            theConfirmCode = this.getConfirmCode();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "confirmCode", theConfirmCode), currentHashCode, theConfirmCode, (this.confirmCode!= null));
        }
        {
            boolean theDefaultPassword;
            theDefaultPassword = this.isDefaultPassword();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "defaultPassword", theDefaultPassword), currentHashCode, theDefaultPassword, true);
        }
        {
            String theToken;
            theToken = this.getToken();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "token", theToken), currentHashCode, theToken, (this.token!= null));
        }
        {
            Gender theGender;
            theGender = this.getGender();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "gender", theGender), currentHashCode, theGender, (this.gender!= null));
        }
        {
            boolean theActive;
            theActive = this.isActive();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "active", theActive), currentHashCode, theActive, true);
        }
        {
            List<String> theExternalIds;
            theExternalIds = (((this.externalIds!= null)&&(!this.externalIds.isEmpty()))?this.getExternalIds():null);
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "externalIds", theExternalIds), currentHashCode, theExternalIds, ((this.externalIds!= null)&&(!this.externalIds.isEmpty())));
        }
        {
            List<String> theRoles;
            theRoles = (((this.roles!= null)&&(!this.roles.isEmpty()))?this.getRoles():null);
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "roles", theRoles), currentHashCode, theRoles, ((this.roles!= null)&&(!this.roles.isEmpty())));
        }
        {
            List<String> theGroups;
            theGroups = (((this.groups!= null)&&(!this.groups.isEmpty()))?this.getGroups():null);
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "groups", theGroups), currentHashCode, theGroups, ((this.groups!= null)&&(!this.groups.isEmpty())));
        }
        return currentHashCode;
    }

    @Override
    public int hashCode() {
        final HashCodeStrategy strategy = JAXBHashCodeStrategy.getInstance();
        return this.hashCode(null, strategy);
    }

    @Override
    public void mergeFrom(Object left, Object right) {
        final MergeStrategy strategy = JAXBMergeStrategy.getInstance();
        mergeFrom(null, null, left, right, strategy);
    }

    @Override
    public void mergeFrom(ObjectLocator leftLocator, ObjectLocator rightLocator, Object left, Object right, MergeStrategy strategy) {
        if (right instanceof Person) {
            final Person target = this;
            final Person leftObject = ((Person) left);
            final Person rightObject = ((Person) right);
            {
                Boolean idShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, (leftObject.id!= null), (rightObject.id!= null));
                if (idShouldBeMergedAndSet == Boolean.TRUE) {
                    String lhsId;
                    lhsId = leftObject.getId();
                    String rhsId;
                    rhsId = rightObject.getId();
                    String mergedId = ((String) strategy.merge(LocatorUtils.property(leftLocator, "id", lhsId), LocatorUtils.property(rightLocator, "id", rhsId), lhsId, rhsId, (leftObject.id!= null), (rightObject.id!= null)));
                    target.setId(mergedId);
                } else {
                    if (idShouldBeMergedAndSet == Boolean.FALSE) {
                        target.id = null;
                    }
                }
            }
            {
                Boolean loginShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, (leftObject.login!= null), (rightObject.login!= null));
                if (loginShouldBeMergedAndSet == Boolean.TRUE) {
                    String lhsLogin;
                    lhsLogin = leftObject.getLogin();
                    String rhsLogin;
                    rhsLogin = rightObject.getLogin();
                    String mergedLogin = ((String) strategy.merge(LocatorUtils.property(leftLocator, "login", lhsLogin), LocatorUtils.property(rightLocator, "login", rhsLogin), lhsLogin, rhsLogin, (leftObject.login!= null), (rightObject.login!= null)));
                    target.setLogin(mergedLogin);
                } else {
                    if (loginShouldBeMergedAndSet == Boolean.FALSE) {
                        target.login = null;
                    }
                }
            }
            {
                Boolean passwordShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, (leftObject.password!= null), (rightObject.password!= null));
                if (passwordShouldBeMergedAndSet == Boolean.TRUE) {
                    String lhsPassword;
                    lhsPassword = leftObject.getPassword();
                    String rhsPassword;
                    rhsPassword = rightObject.getPassword();
                    String mergedPassword = ((String) strategy.merge(LocatorUtils.property(leftLocator, "password", lhsPassword), LocatorUtils.property(rightLocator, "password", rhsPassword), lhsPassword, rhsPassword, (leftObject.password!= null), (rightObject.password!= null)));
                    target.setPassword(mergedPassword);
                } else {
                    if (passwordShouldBeMergedAndSet == Boolean.FALSE) {
                        target.password = null;
                    }
                }
            }
            {
                Boolean passwordExpirationTimeShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, true, true);
                if (passwordExpirationTimeShouldBeMergedAndSet == Boolean.TRUE) {
                    long lhsPasswordExpirationTime;
                    lhsPasswordExpirationTime = leftObject.getPasswordExpirationTime();
                    long rhsPasswordExpirationTime;
                    rhsPasswordExpirationTime = rightObject.getPasswordExpirationTime();
                    long mergedPasswordExpirationTime = ((long) strategy.merge(LocatorUtils.property(leftLocator, "passwordExpirationTime", lhsPasswordExpirationTime), LocatorUtils.property(rightLocator, "passwordExpirationTime", rhsPasswordExpirationTime), lhsPasswordExpirationTime, rhsPasswordExpirationTime, true, true));
                    target.setPasswordExpirationTime(mergedPasswordExpirationTime);
                } else {
                    if (passwordExpirationTimeShouldBeMergedAndSet == Boolean.FALSE) {
                    }
                }
            }
            {
                Boolean firstNameShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, (leftObject.firstName!= null), (rightObject.firstName!= null));
                if (firstNameShouldBeMergedAndSet == Boolean.TRUE) {
                    String lhsFirstName;
                    lhsFirstName = leftObject.getFirstName();
                    String rhsFirstName;
                    rhsFirstName = rightObject.getFirstName();
                    String mergedFirstName = ((String) strategy.merge(LocatorUtils.property(leftLocator, "firstName", lhsFirstName), LocatorUtils.property(rightLocator, "firstName", rhsFirstName), lhsFirstName, rhsFirstName, (leftObject.firstName!= null), (rightObject.firstName!= null)));
                    target.setFirstName(mergedFirstName);
                } else {
                    if (firstNameShouldBeMergedAndSet == Boolean.FALSE) {
                        target.firstName = null;
                    }
                }
            }
            {
                Boolean lastNameShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, (leftObject.lastName!= null), (rightObject.lastName!= null));
                if (lastNameShouldBeMergedAndSet == Boolean.TRUE) {
                    String lhsLastName;
                    lhsLastName = leftObject.getLastName();
                    String rhsLastName;
                    rhsLastName = rightObject.getLastName();
                    String mergedLastName = ((String) strategy.merge(LocatorUtils.property(leftLocator, "lastName", lhsLastName), LocatorUtils.property(rightLocator, "lastName", rhsLastName), lhsLastName, rhsLastName, (leftObject.lastName!= null), (rightObject.lastName!= null)));
                    target.setLastName(mergedLastName);
                } else {
                    if (lastNameShouldBeMergedAndSet == Boolean.FALSE) {
                        target.lastName = null;
                    }
                }
            }
            {
                Boolean middleNameShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, (leftObject.middleName!= null), (rightObject.middleName!= null));
                if (middleNameShouldBeMergedAndSet == Boolean.TRUE) {
                    String lhsMiddleName;
                    lhsMiddleName = leftObject.getMiddleName();
                    String rhsMiddleName;
                    rhsMiddleName = rightObject.getMiddleName();
                    String mergedMiddleName = ((String) strategy.merge(LocatorUtils.property(leftLocator, "middleName", lhsMiddleName), LocatorUtils.property(rightLocator, "middleName", rhsMiddleName), lhsMiddleName, rhsMiddleName, (leftObject.middleName!= null), (rightObject.middleName!= null)));
                    target.setMiddleName(mergedMiddleName);
                } else {
                    if (middleNameShouldBeMergedAndSet == Boolean.FALSE) {
                        target.middleName = null;
                    }
                }
            }
            {
                Boolean prefixShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, (leftObject.prefix!= null), (rightObject.prefix!= null));
                if (prefixShouldBeMergedAndSet == Boolean.TRUE) {
                    String lhsPrefix;
                    lhsPrefix = leftObject.getPrefix();
                    String rhsPrefix;
                    rhsPrefix = rightObject.getPrefix();
                    String mergedPrefix = ((String) strategy.merge(LocatorUtils.property(leftLocator, "prefix", lhsPrefix), LocatorUtils.property(rightLocator, "prefix", rhsPrefix), lhsPrefix, rhsPrefix, (leftObject.prefix!= null), (rightObject.prefix!= null)));
                    target.setPrefix(mergedPrefix);
                } else {
                    if (prefixShouldBeMergedAndSet == Boolean.FALSE) {
                        target.prefix = null;
                    }
                }
            }
            {
                Boolean suffixShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, (leftObject.suffix!= null), (rightObject.suffix!= null));
                if (suffixShouldBeMergedAndSet == Boolean.TRUE) {
                    String lhsSuffix;
                    lhsSuffix = leftObject.getSuffix();
                    String rhsSuffix;
                    rhsSuffix = rightObject.getSuffix();
                    String mergedSuffix = ((String) strategy.merge(LocatorUtils.property(leftLocator, "suffix", lhsSuffix), LocatorUtils.property(rightLocator, "suffix", rhsSuffix), lhsSuffix, rhsSuffix, (leftObject.suffix!= null), (rightObject.suffix!= null)));
                    target.setSuffix(mergedSuffix);
                } else {
                    if (suffixShouldBeMergedAndSet == Boolean.FALSE) {
                        target.suffix = null;
                    }
                }
            }
            {
                Boolean birthDateShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, true, true);
                if (birthDateShouldBeMergedAndSet == Boolean.TRUE) {
                    long lhsBirthDate;
                    lhsBirthDate = leftObject.getBirthDate();
                    long rhsBirthDate;
                    rhsBirthDate = rightObject.getBirthDate();
                    long mergedBirthDate = ((long) strategy.merge(LocatorUtils.property(leftLocator, "birthDate", lhsBirthDate), LocatorUtils.property(rightLocator, "birthDate", rhsBirthDate), lhsBirthDate, rhsBirthDate, true, true));
                    target.setBirthDate(mergedBirthDate);
                } else {
                    if (birthDateShouldBeMergedAndSet == Boolean.FALSE) {
                    }
                }
            }
            {
                Boolean deletedShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, true, true);
                if (deletedShouldBeMergedAndSet == Boolean.TRUE) {
                    boolean lhsDeleted;
                    lhsDeleted = leftObject.isDeleted();
                    boolean rhsDeleted;
                    rhsDeleted = rightObject.isDeleted();
                    boolean mergedDeleted = ((boolean) strategy.merge(LocatorUtils.property(leftLocator, "deleted", lhsDeleted), LocatorUtils.property(rightLocator, "deleted", rhsDeleted), lhsDeleted, rhsDeleted, true, true));
                    target.setDeleted(mergedDeleted);
                } else {
                    if (deletedShouldBeMergedAndSet == Boolean.FALSE) {
                    }
                }
            }
            {
                Boolean confirmedShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, true, true);
                if (confirmedShouldBeMergedAndSet == Boolean.TRUE) {
                    boolean lhsConfirmed;
                    lhsConfirmed = leftObject.isConfirmed();
                    boolean rhsConfirmed;
                    rhsConfirmed = rightObject.isConfirmed();
                    boolean mergedConfirmed = ((boolean) strategy.merge(LocatorUtils.property(leftLocator, "confirmed", lhsConfirmed), LocatorUtils.property(rightLocator, "confirmed", rhsConfirmed), lhsConfirmed, rhsConfirmed, true, true));
                    target.setConfirmed(mergedConfirmed);
                } else {
                    if (confirmedShouldBeMergedAndSet == Boolean.FALSE) {
                    }
                }
            }
            {
                Boolean confirmCodeShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, (leftObject.confirmCode!= null), (rightObject.confirmCode!= null));
                if (confirmCodeShouldBeMergedAndSet == Boolean.TRUE) {
                    String lhsConfirmCode;
                    lhsConfirmCode = leftObject.getConfirmCode();
                    String rhsConfirmCode;
                    rhsConfirmCode = rightObject.getConfirmCode();
                    String mergedConfirmCode = ((String) strategy.merge(LocatorUtils.property(leftLocator, "confirmCode", lhsConfirmCode), LocatorUtils.property(rightLocator, "confirmCode", rhsConfirmCode), lhsConfirmCode, rhsConfirmCode, (leftObject.confirmCode!= null), (rightObject.confirmCode!= null)));
                    target.setConfirmCode(mergedConfirmCode);
                } else {
                    if (confirmCodeShouldBeMergedAndSet == Boolean.FALSE) {
                        target.confirmCode = null;
                    }
                }
            }
            {
                Boolean defaultPasswordShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, true, true);
                if (defaultPasswordShouldBeMergedAndSet == Boolean.TRUE) {
                    boolean lhsDefaultPassword;
                    lhsDefaultPassword = leftObject.isDefaultPassword();
                    boolean rhsDefaultPassword;
                    rhsDefaultPassword = rightObject.isDefaultPassword();
                    boolean mergedDefaultPassword = ((boolean) strategy.merge(LocatorUtils.property(leftLocator, "defaultPassword", lhsDefaultPassword), LocatorUtils.property(rightLocator, "defaultPassword", rhsDefaultPassword), lhsDefaultPassword, rhsDefaultPassword, true, true));
                    target.setDefaultPassword(mergedDefaultPassword);
                } else {
                    if (defaultPasswordShouldBeMergedAndSet == Boolean.FALSE) {
                    }
                }
            }
            {
                Boolean tokenShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, (leftObject.token!= null), (rightObject.token!= null));
                if (tokenShouldBeMergedAndSet == Boolean.TRUE) {
                    String lhsToken;
                    lhsToken = leftObject.getToken();
                    String rhsToken;
                    rhsToken = rightObject.getToken();
                    String mergedToken = ((String) strategy.merge(LocatorUtils.property(leftLocator, "token", lhsToken), LocatorUtils.property(rightLocator, "token", rhsToken), lhsToken, rhsToken, (leftObject.token!= null), (rightObject.token!= null)));
                    target.setToken(mergedToken);
                } else {
                    if (tokenShouldBeMergedAndSet == Boolean.FALSE) {
                        target.token = null;
                    }
                }
            }
            {
                Boolean genderShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, (leftObject.gender!= null), (rightObject.gender!= null));
                if (genderShouldBeMergedAndSet == Boolean.TRUE) {
                    Gender lhsGender;
                    lhsGender = leftObject.getGender();
                    Gender rhsGender;
                    rhsGender = rightObject.getGender();
                    Gender mergedGender = ((Gender) strategy.merge(LocatorUtils.property(leftLocator, "gender", lhsGender), LocatorUtils.property(rightLocator, "gender", rhsGender), lhsGender, rhsGender, (leftObject.gender!= null), (rightObject.gender!= null)));
                    target.setGender(mergedGender);
                } else {
                    if (genderShouldBeMergedAndSet == Boolean.FALSE) {
                        target.gender = null;
                    }
                }
            }
            {
                Boolean activeShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, true, true);
                if (activeShouldBeMergedAndSet == Boolean.TRUE) {
                    boolean lhsActive;
                    lhsActive = leftObject.isActive();
                    boolean rhsActive;
                    rhsActive = rightObject.isActive();
                    boolean mergedActive = ((boolean) strategy.merge(LocatorUtils.property(leftLocator, "active", lhsActive), LocatorUtils.property(rightLocator, "active", rhsActive), lhsActive, rhsActive, true, true));
                    target.setActive(mergedActive);
                } else {
                    if (activeShouldBeMergedAndSet == Boolean.FALSE) {
                    }
                }
            }
            {
                Boolean externalIdsShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, ((leftObject.externalIds!= null)&&(!leftObject.externalIds.isEmpty())), ((rightObject.externalIds!= null)&&(!rightObject.externalIds.isEmpty())));
                if (externalIdsShouldBeMergedAndSet == Boolean.TRUE) {
                    List<String> lhsExternalIds;
                    lhsExternalIds = (((leftObject.externalIds!= null)&&(!leftObject.externalIds.isEmpty()))?leftObject.getExternalIds():null);
                    List<String> rhsExternalIds;
                    rhsExternalIds = (((rightObject.externalIds!= null)&&(!rightObject.externalIds.isEmpty()))?rightObject.getExternalIds():null);
                    List<String> mergedExternalIds = ((List<String> ) strategy.merge(LocatorUtils.property(leftLocator, "externalIds", lhsExternalIds), LocatorUtils.property(rightLocator, "externalIds", rhsExternalIds), lhsExternalIds, rhsExternalIds, ((leftObject.externalIds!= null)&&(!leftObject.externalIds.isEmpty())), ((rightObject.externalIds!= null)&&(!rightObject.externalIds.isEmpty()))));
                    target.externalIds = null;
                    if (mergedExternalIds!= null) {
                        List<String> uniqueExternalIdsl = target.getExternalIds();
                        uniqueExternalIdsl.addAll(mergedExternalIds);
                    }
                } else {
                    if (externalIdsShouldBeMergedAndSet == Boolean.FALSE) {
                        target.externalIds = null;
                    }
                }
            }
            {
                Boolean rolesShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, ((leftObject.roles!= null)&&(!leftObject.roles.isEmpty())), ((rightObject.roles!= null)&&(!rightObject.roles.isEmpty())));
                if (rolesShouldBeMergedAndSet == Boolean.TRUE) {
                    List<String> lhsRoles;
                    lhsRoles = (((leftObject.roles!= null)&&(!leftObject.roles.isEmpty()))?leftObject.getRoles():null);
                    List<String> rhsRoles;
                    rhsRoles = (((rightObject.roles!= null)&&(!rightObject.roles.isEmpty()))?rightObject.getRoles():null);
                    List<String> mergedRoles = ((List<String> ) strategy.merge(LocatorUtils.property(leftLocator, "roles", lhsRoles), LocatorUtils.property(rightLocator, "roles", rhsRoles), lhsRoles, rhsRoles, ((leftObject.roles!= null)&&(!leftObject.roles.isEmpty())), ((rightObject.roles!= null)&&(!rightObject.roles.isEmpty()))));
                    target.roles = null;
                    if (mergedRoles!= null) {
                        List<String> uniqueRolesl = target.getRoles();
                        uniqueRolesl.addAll(mergedRoles);
                    }
                } else {
                    if (rolesShouldBeMergedAndSet == Boolean.FALSE) {
                        target.roles = null;
                    }
                }
            }
            {
                Boolean groupsShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, ((leftObject.groups!= null)&&(!leftObject.groups.isEmpty())), ((rightObject.groups!= null)&&(!rightObject.groups.isEmpty())));
                if (groupsShouldBeMergedAndSet == Boolean.TRUE) {
                    List<String> lhsGroups;
                    lhsGroups = (((leftObject.groups!= null)&&(!leftObject.groups.isEmpty()))?leftObject.getGroups():null);
                    List<String> rhsGroups;
                    rhsGroups = (((rightObject.groups!= null)&&(!rightObject.groups.isEmpty()))?rightObject.getGroups():null);
                    List<String> mergedGroups = ((List<String> ) strategy.merge(LocatorUtils.property(leftLocator, "groups", lhsGroups), LocatorUtils.property(rightLocator, "groups", rhsGroups), lhsGroups, rhsGroups, ((leftObject.groups!= null)&&(!leftObject.groups.isEmpty())), ((rightObject.groups!= null)&&(!rightObject.groups.isEmpty()))));
                    target.groups = null;
                    if (mergedGroups!= null) {
                        List<String> uniqueGroupsl = target.getGroups();
                        uniqueGroupsl.addAll(mergedGroups);
                    }
                } else {
                    if (groupsShouldBeMergedAndSet == Boolean.FALSE) {
                        target.groups = null;
                    }
                }
            }
        }
    }

    /**
     * Sets the value of the id property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     * @return
     *     The class instance
     */
    public Person withId(String value) {
        setId(value);
        return this;
    }

    /**
     * Sets the value of the login property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     * @return
     *     The class instance
     */
    public Person withLogin(String value) {
        setLogin(value);
        return this;
    }

    /**
     * Sets the value of the password property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     * @return
     *     The class instance
     */
    public Person withPassword(String value) {
        setPassword(value);
        return this;
    }

    /**
     * Sets the value of the passwordExpirationTime property.
     * 
     * @param value
     *     allowed object is
     *     long
     * @return
     *     The class instance
     */
    public Person withPasswordExpirationTime(long value) {
        setPasswordExpirationTime(value);
        return this;
    }

    /**
     * Sets the value of the firstName property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     * @return
     *     The class instance
     */
    public Person withFirstName(String value) {
        setFirstName(value);
        return this;
    }

    /**
     * Sets the value of the lastName property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     * @return
     *     The class instance
     */
    public Person withLastName(String value) {
        setLastName(value);
        return this;
    }

    /**
     * Sets the value of the middleName property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     * @return
     *     The class instance
     */
    public Person withMiddleName(String value) {
        setMiddleName(value);
        return this;
    }

    /**
     * Sets the value of the prefix property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     * @return
     *     The class instance
     */
    public Person withPrefix(String value) {
        setPrefix(value);
        return this;
    }

    /**
     * Sets the value of the suffix property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     * @return
     *     The class instance
     */
    public Person withSuffix(String value) {
        setSuffix(value);
        return this;
    }

    /**
     * Sets the value of the birthDate property.
     * 
     * @param value
     *     allowed object is
     *     long
     * @return
     *     The class instance
     */
    public Person withBirthDate(long value) {
        setBirthDate(value);
        return this;
    }

    /**
     * Sets the value of the deleted property.
     * 
     * @param value
     *     allowed object is
     *     boolean
     * @return
     *     The class instance
     */
    public Person withDeleted(boolean value) {
        setDeleted(value);
        return this;
    }

    /**
     * Sets the value of the confirmed property.
     * 
     * @param value
     *     allowed object is
     *     boolean
     * @return
     *     The class instance
     */
    public Person withConfirmed(boolean value) {
        setConfirmed(value);
        return this;
    }

    /**
     * Sets the value of the confirmCode property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     * @return
     *     The class instance
     */
    public Person withConfirmCode(String value) {
        setConfirmCode(value);
        return this;
    }

    /**
     * Sets the value of the defaultPassword property.
     * 
     * @param value
     *     allowed object is
     *     boolean
     * @return
     *     The class instance
     */
    public Person withDefaultPassword(boolean value) {
        setDefaultPassword(value);
        return this;
    }

    /**
     * Sets the value of the token property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     * @return
     *     The class instance
     */
    public Person withToken(String value) {
        setToken(value);
        return this;
    }

    /**
     * Sets the value of the gender property.
     * 
     * @param value
     *     allowed object is
     *     {@link Gender }
     * @return
     *     The class instance
     */
    public Person withGender(Gender value) {
        setGender(value);
        return this;
    }

    /**
     * Sets the value of the active property.
     * 
     * @param value
     *     allowed object is
     *     boolean
     * @return
     *     The class instance
     */
    public Person withActive(boolean value) {
        setActive(value);
        return this;
    }

    /**
     * Adds objects to the list of ExternalIds using add method
     * 
     * @param values
     *     objects to add to the list ExternalIds
     * @return
     *     The class instance
     */
    public Person withExternalIds(String... values) {
        if (values!= null) {
            for (String value: values) {
                getExternalIds().add(value);
            }
        }
        return this;
    }

    /**
     * Adds objects to the list of ExternalIds using addAll method
     * 
     * @param values
     *     objects to add to the list ExternalIds
     * @return
     *     The class instance
     */
    public Person withExternalIds(Collection<String> values) {
        if (values!= null) {
            getExternalIds().addAll(values);
        }
        return this;
    }

    /**
     * Adds objects to the list of Roles using add method
     * 
     * @param values
     *     objects to add to the list Roles
     * @return
     *     The class instance
     */
    public Person withRoles(String... values) {
        if (values!= null) {
            for (String value: values) {
                getRoles().add(value);
            }
        }
        return this;
    }

    /**
     * Adds objects to the list of Roles using addAll method
     * 
     * @param values
     *     objects to add to the list Roles
     * @return
     *     The class instance
     */
    public Person withRoles(Collection<String> values) {
        if (values!= null) {
            getRoles().addAll(values);
        }
        return this;
    }

    /**
     * Adds objects to the list of Groups using add method
     * 
     * @param values
     *     objects to add to the list Groups
     * @return
     *     The class instance
     */
    public Person withGroups(String... values) {
        if (values!= null) {
            for (String value: values) {
                getGroups().add(value);
            }
        }
        return this;
    }

    /**
     * Adds objects to the list of Groups using addAll method
     * 
     * @param values
     *     objects to add to the list Groups
     * @return
     *     The class instance
     */
    public Person withGroups(Collection<String> values) {
        if (values!= null) {
            getGroups().addAll(values);
        }
        return this;
    }

    public void setExternalIds(List<String> value) {
        this.externalIds = value;
    }

    public void setRoles(List<String> value) {
        this.roles = value;
    }

    public void setGroups(List<String> value) {
        this.groups = value;
    }

}
