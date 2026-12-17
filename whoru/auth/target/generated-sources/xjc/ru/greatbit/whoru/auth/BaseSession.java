package ru.greatbit.whoru.auth;

import java.io.Serializable;
import java.security.Principal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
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
 * <p>Java class for BaseSession complex type</p>.
 * 
 * <p>The following schema fragment specifies the expected content contained within this class.</p>
 * 
 * <pre>{@code
 * <complexType name="BaseSession">
 *   <complexContent>
 *     <restriction base="{http://www.w3.org/2001/XMLSchema}anyType">
 *       <sequence>
 *         <element name="id" type="{http://www.w3.org/2001/XMLSchema}string"/>
 *         <element name="timeout" type="{http://www.w3.org/2001/XMLSchema}long"/>
 *         <element name="login" type="{http://www.w3.org/2001/XMLSchema}string"/>
 *         <element name="name" type="{http://www.w3.org/2001/XMLSchema}string"/>
 *         <element name="permissions" type="{http://www.w3.org/2001/XMLSchema}string" maxOccurs="unbounded" minOccurs="0"/>
 *         <element name="person" type="{urn:auth.whoru.greatbit.ru}Person"/>
 *         <element name="isAdmin" type="{http://www.w3.org/2001/XMLSchema}boolean"/>
 *       </sequence>
 *     </restriction>
 *   </complexContent>
 * </complexType>
 * }</pre>
 * 
 * 
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "BaseSession", propOrder = {
    "id",
    "timeout",
    "login",
    "name",
    "permissions",
    "person",
    "isAdmin"
})
public class BaseSession implements Serializable, Cloneable, Principal, CopyTo, Equals, HashCode, MergeFrom, ToString
{

    private static final long serialVersionUID = 1L;
    @XmlElement(required = true)
    protected String id;
    protected long timeout;
    @XmlElement(required = true)
    protected String login;
    @XmlElement(required = true)
    protected String name;
    protected List<String> permissions;
    @XmlElement(required = true)
    protected Person person;
    protected boolean isAdmin;

    /**
     * Default no-arg constructor
     * 
     */
    public BaseSession() {
        super();
    }

    /**
     * Fully-initialising value constructor
     * 
     */
    public BaseSession(final String id, final long timeout, final String login, final String name, final List<String> permissions, final Person person, final boolean isAdmin) {
        this.id = id;
        this.timeout = timeout;
        this.login = login;
        this.name = name;
        this.permissions = permissions;
        this.person = person;
        this.isAdmin = isAdmin;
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
     * Gets the value of the timeout property.
     * 
     */
    public long getTimeout() {
        return timeout;
    }

    /**
     * Sets the value of the timeout property.
     * 
     */
    public void setTimeout(long value) {
        this.timeout = value;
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
     * Gets the value of the name property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getName() {
        return name;
    }

    /**
     * Sets the value of the name property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setName(String value) {
        this.name = value;
    }

    /**
     * Gets the value of the permissions property.
     * 
     * <p>This accessor method returns a reference to the live list,
     * not a snapshot. Therefore, any modification you make to the
     * returned list will be present inside the Jakarta XML Binding object.
     * This is why there is not a {@code set} method for the permissions property.</p>
     * 
     * <p>
     * For example, to add a new item, do as follows:
     * </p>
     * <pre>
     * getPermissions().add(newItem);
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
     *     The value of the permissions property.
     */
    public List<String> getPermissions() {
        if (permissions == null) {
            permissions = new ArrayList<>();
        }
        return this.permissions;
    }

    /**
     * Gets the value of the person property.
     * 
     * @return
     *     possible object is
     *     {@link Person }
     *     
     */
    public Person getPerson() {
        return person;
    }

    /**
     * Sets the value of the person property.
     * 
     * @param value
     *     allowed object is
     *     {@link Person }
     *     
     */
    public void setPerson(Person value) {
        this.person = value;
    }

    /**
     * Gets the value of the isAdmin property.
     * 
     */
    public boolean isIsAdmin() {
        return isAdmin;
    }

    /**
     * Sets the value of the isAdmin property.
     * 
     */
    public void setIsAdmin(boolean value) {
        this.isAdmin = value;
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
        if (draftCopy instanceof BaseSession) {
            final BaseSession copy = ((BaseSession) draftCopy);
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
                Boolean timeoutShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, true);
                if (timeoutShouldBeCopiedAndSet == Boolean.TRUE) {
                    long sourceTimeout;
                    sourceTimeout = this.getTimeout();
                    long copyTimeout = strategy.copy(LocatorUtils.property(locator, "timeout", sourceTimeout), sourceTimeout, true);
                    copy.setTimeout(copyTimeout);
                } else {
                    if (timeoutShouldBeCopiedAndSet == Boolean.FALSE) {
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
                Boolean nameShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, (this.name!= null));
                if (nameShouldBeCopiedAndSet == Boolean.TRUE) {
                    String sourceName;
                    sourceName = this.getName();
                    String copyName = ((String) strategy.copy(LocatorUtils.property(locator, "name", sourceName), sourceName, (this.name!= null)));
                    copy.setName(copyName);
                } else {
                    if (nameShouldBeCopiedAndSet == Boolean.FALSE) {
                        copy.name = null;
                    }
                }
            }
            {
                Boolean permissionsShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, ((this.permissions!= null)&&(!this.permissions.isEmpty())));
                if (permissionsShouldBeCopiedAndSet == Boolean.TRUE) {
                    List<String> sourcePermissions;
                    sourcePermissions = (((this.permissions!= null)&&(!this.permissions.isEmpty()))?this.getPermissions():null);
                    @SuppressWarnings("unchecked")
                    List<String> copyPermissions = ((List<String> ) strategy.copy(LocatorUtils.property(locator, "permissions", sourcePermissions), sourcePermissions, ((this.permissions!= null)&&(!this.permissions.isEmpty()))));
                    copy.permissions = null;
                    if (copyPermissions!= null) {
                        List<String> uniquePermissionsl = copy.getPermissions();
                        uniquePermissionsl.addAll(copyPermissions);
                    }
                } else {
                    if (permissionsShouldBeCopiedAndSet == Boolean.FALSE) {
                        copy.permissions = null;
                    }
                }
            }
            {
                Boolean personShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, (this.person!= null));
                if (personShouldBeCopiedAndSet == Boolean.TRUE) {
                    Person sourcePerson;
                    sourcePerson = this.getPerson();
                    Person copyPerson = ((Person) strategy.copy(LocatorUtils.property(locator, "person", sourcePerson), sourcePerson, (this.person!= null)));
                    copy.setPerson(copyPerson);
                } else {
                    if (personShouldBeCopiedAndSet == Boolean.FALSE) {
                        copy.person = null;
                    }
                }
            }
            {
                Boolean isAdminShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, true);
                if (isAdminShouldBeCopiedAndSet == Boolean.TRUE) {
                    boolean sourceIsAdmin;
                    sourceIsAdmin = this.isIsAdmin();
                    boolean copyIsAdmin = strategy.copy(LocatorUtils.property(locator, "isAdmin", sourceIsAdmin), sourceIsAdmin, true);
                    copy.setIsAdmin(copyIsAdmin);
                } else {
                    if (isAdminShouldBeCopiedAndSet == Boolean.FALSE) {
                    }
                }
            }
        }
        return draftCopy;
    }

    @Override
    public Object createNewInstance() {
        return new BaseSession();
    }

    @Override
    public boolean equals(ObjectLocator thisLocator, ObjectLocator thatLocator, Object object, EqualsStrategy strategy) {
        if ((object == null)||(this.getClass()!= object.getClass())) {
            return false;
        }
        if (this == object) {
            return true;
        }
        final BaseSession that = ((BaseSession) object);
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
            long lhsTimeout;
            lhsTimeout = this.getTimeout();
            long rhsTimeout;
            rhsTimeout = that.getTimeout();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "timeout", lhsTimeout), LocatorUtils.property(thatLocator, "timeout", rhsTimeout), lhsTimeout, rhsTimeout, true, true)) {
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
            String lhsName;
            lhsName = this.getName();
            String rhsName;
            rhsName = that.getName();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "name", lhsName), LocatorUtils.property(thatLocator, "name", rhsName), lhsName, rhsName, (this.name!= null), (that.name!= null))) {
                return false;
            }
        }
        {
            List<String> lhsPermissions;
            lhsPermissions = (((this.permissions!= null)&&(!this.permissions.isEmpty()))?this.getPermissions():null);
            List<String> rhsPermissions;
            rhsPermissions = (((that.permissions!= null)&&(!that.permissions.isEmpty()))?that.getPermissions():null);
            if (!strategy.equals(LocatorUtils.property(thisLocator, "permissions", lhsPermissions), LocatorUtils.property(thatLocator, "permissions", rhsPermissions), lhsPermissions, rhsPermissions, ((this.permissions!= null)&&(!this.permissions.isEmpty())), ((that.permissions!= null)&&(!that.permissions.isEmpty())))) {
                return false;
            }
        }
        {
            Person lhsPerson;
            lhsPerson = this.getPerson();
            Person rhsPerson;
            rhsPerson = that.getPerson();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "person", lhsPerson), LocatorUtils.property(thatLocator, "person", rhsPerson), lhsPerson, rhsPerson, (this.person!= null), (that.person!= null))) {
                return false;
            }
        }
        {
            boolean lhsIsAdmin;
            lhsIsAdmin = this.isIsAdmin();
            boolean rhsIsAdmin;
            rhsIsAdmin = that.isIsAdmin();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "isAdmin", lhsIsAdmin), LocatorUtils.property(thatLocator, "isAdmin", rhsIsAdmin), lhsIsAdmin, rhsIsAdmin, true, true)) {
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
            long theTimeout;
            theTimeout = this.getTimeout();
            strategy.appendField(locator, this, "timeout", buffer, theTimeout, true);
        }
        {
            String theLogin;
            theLogin = this.getLogin();
            strategy.appendField(locator, this, "login", buffer, theLogin, (this.login!= null));
        }
        {
            String theName;
            theName = this.getName();
            strategy.appendField(locator, this, "name", buffer, theName, (this.name!= null));
        }
        {
            List<String> thePermissions;
            thePermissions = (((this.permissions!= null)&&(!this.permissions.isEmpty()))?this.getPermissions():null);
            strategy.appendField(locator, this, "permissions", buffer, thePermissions, ((this.permissions!= null)&&(!this.permissions.isEmpty())));
        }
        {
            Person thePerson;
            thePerson = this.getPerson();
            strategy.appendField(locator, this, "person", buffer, thePerson, (this.person!= null));
        }
        {
            boolean theIsAdmin;
            theIsAdmin = this.isIsAdmin();
            strategy.appendField(locator, this, "isAdmin", buffer, theIsAdmin, true);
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
            long theTimeout;
            theTimeout = this.getTimeout();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "timeout", theTimeout), currentHashCode, theTimeout, true);
        }
        {
            String theLogin;
            theLogin = this.getLogin();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "login", theLogin), currentHashCode, theLogin, (this.login!= null));
        }
        {
            String theName;
            theName = this.getName();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "name", theName), currentHashCode, theName, (this.name!= null));
        }
        {
            List<String> thePermissions;
            thePermissions = (((this.permissions!= null)&&(!this.permissions.isEmpty()))?this.getPermissions():null);
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "permissions", thePermissions), currentHashCode, thePermissions, ((this.permissions!= null)&&(!this.permissions.isEmpty())));
        }
        {
            Person thePerson;
            thePerson = this.getPerson();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "person", thePerson), currentHashCode, thePerson, (this.person!= null));
        }
        {
            boolean theIsAdmin;
            theIsAdmin = this.isIsAdmin();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "isAdmin", theIsAdmin), currentHashCode, theIsAdmin, true);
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
        if (right instanceof BaseSession) {
            final BaseSession target = this;
            final BaseSession leftObject = ((BaseSession) left);
            final BaseSession rightObject = ((BaseSession) right);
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
                Boolean timeoutShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, true, true);
                if (timeoutShouldBeMergedAndSet == Boolean.TRUE) {
                    long lhsTimeout;
                    lhsTimeout = leftObject.getTimeout();
                    long rhsTimeout;
                    rhsTimeout = rightObject.getTimeout();
                    long mergedTimeout = ((long) strategy.merge(LocatorUtils.property(leftLocator, "timeout", lhsTimeout), LocatorUtils.property(rightLocator, "timeout", rhsTimeout), lhsTimeout, rhsTimeout, true, true));
                    target.setTimeout(mergedTimeout);
                } else {
                    if (timeoutShouldBeMergedAndSet == Boolean.FALSE) {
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
                Boolean nameShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, (leftObject.name!= null), (rightObject.name!= null));
                if (nameShouldBeMergedAndSet == Boolean.TRUE) {
                    String lhsName;
                    lhsName = leftObject.getName();
                    String rhsName;
                    rhsName = rightObject.getName();
                    String mergedName = ((String) strategy.merge(LocatorUtils.property(leftLocator, "name", lhsName), LocatorUtils.property(rightLocator, "name", rhsName), lhsName, rhsName, (leftObject.name!= null), (rightObject.name!= null)));
                    target.setName(mergedName);
                } else {
                    if (nameShouldBeMergedAndSet == Boolean.FALSE) {
                        target.name = null;
                    }
                }
            }
            {
                Boolean permissionsShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, ((leftObject.permissions!= null)&&(!leftObject.permissions.isEmpty())), ((rightObject.permissions!= null)&&(!rightObject.permissions.isEmpty())));
                if (permissionsShouldBeMergedAndSet == Boolean.TRUE) {
                    List<String> lhsPermissions;
                    lhsPermissions = (((leftObject.permissions!= null)&&(!leftObject.permissions.isEmpty()))?leftObject.getPermissions():null);
                    List<String> rhsPermissions;
                    rhsPermissions = (((rightObject.permissions!= null)&&(!rightObject.permissions.isEmpty()))?rightObject.getPermissions():null);
                    List<String> mergedPermissions = ((List<String> ) strategy.merge(LocatorUtils.property(leftLocator, "permissions", lhsPermissions), LocatorUtils.property(rightLocator, "permissions", rhsPermissions), lhsPermissions, rhsPermissions, ((leftObject.permissions!= null)&&(!leftObject.permissions.isEmpty())), ((rightObject.permissions!= null)&&(!rightObject.permissions.isEmpty()))));
                    target.permissions = null;
                    if (mergedPermissions!= null) {
                        List<String> uniquePermissionsl = target.getPermissions();
                        uniquePermissionsl.addAll(mergedPermissions);
                    }
                } else {
                    if (permissionsShouldBeMergedAndSet == Boolean.FALSE) {
                        target.permissions = null;
                    }
                }
            }
            {
                Boolean personShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, (leftObject.person!= null), (rightObject.person!= null));
                if (personShouldBeMergedAndSet == Boolean.TRUE) {
                    Person lhsPerson;
                    lhsPerson = leftObject.getPerson();
                    Person rhsPerson;
                    rhsPerson = rightObject.getPerson();
                    Person mergedPerson = ((Person) strategy.merge(LocatorUtils.property(leftLocator, "person", lhsPerson), LocatorUtils.property(rightLocator, "person", rhsPerson), lhsPerson, rhsPerson, (leftObject.person!= null), (rightObject.person!= null)));
                    target.setPerson(mergedPerson);
                } else {
                    if (personShouldBeMergedAndSet == Boolean.FALSE) {
                        target.person = null;
                    }
                }
            }
            {
                Boolean isAdminShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, true, true);
                if (isAdminShouldBeMergedAndSet == Boolean.TRUE) {
                    boolean lhsIsAdmin;
                    lhsIsAdmin = leftObject.isIsAdmin();
                    boolean rhsIsAdmin;
                    rhsIsAdmin = rightObject.isIsAdmin();
                    boolean mergedIsAdmin = ((boolean) strategy.merge(LocatorUtils.property(leftLocator, "isAdmin", lhsIsAdmin), LocatorUtils.property(rightLocator, "isAdmin", rhsIsAdmin), lhsIsAdmin, rhsIsAdmin, true, true));
                    target.setIsAdmin(mergedIsAdmin);
                } else {
                    if (isAdminShouldBeMergedAndSet == Boolean.FALSE) {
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
    public BaseSession withId(String value) {
        setId(value);
        return this;
    }

    /**
     * Sets the value of the timeout property.
     * 
     * @param value
     *     allowed object is
     *     long
     * @return
     *     The class instance
     */
    public BaseSession withTimeout(long value) {
        setTimeout(value);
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
    public BaseSession withLogin(String value) {
        setLogin(value);
        return this;
    }

    /**
     * Sets the value of the name property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     * @return
     *     The class instance
     */
    public BaseSession withName(String value) {
        setName(value);
        return this;
    }

    /**
     * Adds objects to the list of Permissions using add method
     * 
     * @param values
     *     objects to add to the list Permissions
     * @return
     *     The class instance
     */
    public BaseSession withPermissions(String... values) {
        if (values!= null) {
            for (String value: values) {
                getPermissions().add(value);
            }
        }
        return this;
    }

    /**
     * Adds objects to the list of Permissions using addAll method
     * 
     * @param values
     *     objects to add to the list Permissions
     * @return
     *     The class instance
     */
    public BaseSession withPermissions(Collection<String> values) {
        if (values!= null) {
            getPermissions().addAll(values);
        }
        return this;
    }

    /**
     * Sets the value of the person property.
     * 
     * @param value
     *     allowed object is
     *     {@link Person }
     * @return
     *     The class instance
     */
    public BaseSession withPerson(Person value) {
        setPerson(value);
        return this;
    }

    /**
     * Sets the value of the isAdmin property.
     * 
     * @param value
     *     allowed object is
     *     boolean
     * @return
     *     The class instance
     */
    public BaseSession withIsAdmin(boolean value) {
        setIsAdmin(value);
        return this;
    }

    public void setPermissions(List<String> value) {
        this.permissions = value;
    }

}
