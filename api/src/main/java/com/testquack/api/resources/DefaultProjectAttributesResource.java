package com.testquack.api.resources;

import com.testquack.beans.Filter;
import com.testquack.beans.DefaultProjectAttributes;
import com.testquack.services.BaseService;
import com.testquack.services.UserService;
import com.testquack.services.DefaultProjectAttributesService;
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
@Path("/defaultprojectattributes")
public class DefaultProjectAttributesResource extends BaseResource<DefaultProjectAttributes> {

  @Autowired
  private DefaultProjectAttributesService service;

  @Override
  protected Filter initFilter(HttpServletRequest hsr) {
      return FilterUtils.initFilter(request);
  }

  @Override
  protected BaseService<DefaultProjectAttributes> getService() {
    return service;
  }


  @GET
  @Path("/getalldefaultprojattribs/{project}")
  public Collection<DefaultProjectAttributes> getAllDefaultProjectAttributes(
         @PathParam("project") String project) {

    System.out.println("DefaultProjectAttributesResource::getAllDefaultProjectAttributes");
    System.out.flush();

    DefaultProjectAttributesService defaultProjAttribService = (DefaultProjectAttributesService)getService();
    List<DefaultProjectAttributes> dpaList = defaultProjAttribService.findFiltered(getUserSession(), "DefaultProjectAttributes", new Filter().withField("project", project));

    System.out.println("DefaultResource::getall - dpaList: " + dpaList);
    System.out.flush();


    return dpaList;

  }

}



