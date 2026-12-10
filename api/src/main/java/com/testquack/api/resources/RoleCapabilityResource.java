package com.testquack.api.resources;

import com.testquack.beans.Filter;
import com.testquack.beans.RoleCapability;
import com.testquack.beans.Role;
import com.testquack.beans.User;
import com.testquack.beans.Capability;
import com.testquack.services.BaseService;
import com.testquack.services.UserService;
import com.testquack.services.RoleCapabilityService;
import com.testquack.api.utils.FilterUtils;
import org.springframework.beans.factory.annotation.Autowired;
import ru.greatbit.whoru.auth.SessionProvider;
import ru.greatbit.whoru.auth.AuthProvider;
import ru.greatbit.whoru.auth.Session;
import ru.greatbit.whoru.auth.Person;
import ru.greatbit.whoru.jaxrs.Authenticable;


import org.json.*;
import java.util.Set;
import java.util.List;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.MediaType;

import static jakarta.ws.rs.core.Response.ok;

@Authenticable
@Path("/rolecap")
public class RoleCapabilityResource extends BaseResource<RoleCapability> {

  @Autowired
  private RoleCapabilityService service;

  @Override
  protected Filter initFilter(HttpServletRequest hsr) {
      return FilterUtils.initFilter(request);
  }

  @Override
  protected BaseService<RoleCapability> getService() {
    return service;
  }

  @POST
  public Response create(
         RoleCapability entity) {

     RoleCapabilityService service = (RoleCapabilityService) getService();
System.out.println("RoleCapabilityResource:create - RC entity: " + (RoleCapability)entity);
System.out.println("RoleCapabilityResource:create - service: " + service);
System.out.println("RoleCapabilityResource.create - getUserSession: " + getUserSession());
System.out.flush();

    Session session = getUserSession();
    RoleCapability roleCap = (RoleCapability)entity;

    RoleCapabilityService roleCapService = (RoleCapabilityService)getService();

    RoleCapability rolecap = roleCapService.save(session, "RoleCapability", roleCap);

     System.out.println("RoleCapabilityResource::addRoleCap - after service.save");
     System.out.flush();

    JSONObject jsonObj = new JSONObject();
    jsonObj.put("id", rolecap.getId());

    return Response.ok(jsonObj.toString(), MediaType.APPLICATION_JSON).build();

  }


  @DELETE
  @Path("/{id}")
  public Response delete(@PathParam("id") String id) {

     System.out.println("RoleCapabilityResource::delRoleCap - id: " + id);
     System.out.flush();

     RoleCapabilityService roleCapService = (RoleCapabilityService)getService();
     roleCapService.delete(getUserSession(), "RoleCapability", id);

     System.out.println("RoleCapabilityResource::delRoleCap - after service.delete");
     System.out.flush();

     return ok().build();
  }

  @GET
  @Path("/getallroles")
  public List<Role> getAllRoles() {

    System.out.println("RoleCapabilityResource::getAllRoles");
    System.out.flush();

    RoleCapabilityService roleCapService = (RoleCapabilityService)getService();
    List<RoleCapability> listRCs = roleCapService.findFiltered(getUserSession(), "RoleCapability", new Filter());

    List<Role> listRoles = new ArrayList<Role>();
    for (RoleCapability rolecap : listRCs) {
       listRoles.add(rolecap.getRole());
    }

    return listRoles;

  }

  @GET
  @Path("/getcapsforrole/{role}")
  public List<Capability> getCapabilitiesForRole(@PathParam("role") String role) {

    System.out.println("RoleCapabilityResource::getCapsForRole - role: " + role);
    System.out.flush();

    RoleCapabilityService roleCapService = (RoleCapabilityService)getService();
    List<RoleCapability> listRCs = roleCapService.findFiltered(getUserSession(), "RoleCapability", new Filter().withField("role", Role.fromValue(role)));

    List<Capability> listCaps = new ArrayList<Capability>();
    for (RoleCapability rolecap : listRCs) {
      if (rolecap.getRole() == Role.fromValue(role)) {
        listCaps.add(rolecap.getCapability());
      }
    }

    return listCaps;

  }


}



