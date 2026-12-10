package com.testquack.api.resources;

import com.testquack.api.utils.FilterUtils;
import com.testquack.beans.Entity;
import com.testquack.beans.Event;
import com.testquack.beans.Filter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Response;
import java.util.Collection;

import static jakarta.ws.rs.core.Response.ok;

public abstract class BaseCrudResource<E extends Entity> extends BaseResource<E> {


    @Override
    protected Filter initFilter(HttpServletRequest hsr) {
        return FilterUtils.initFilter(request);
    }

    @GET
    @Path("/")
    public Collection<E> findFiltered(@PathParam("projectId") String projectId) {
        return getService().findFiltered(getUserSession(), projectId, initFilter(request));
    }

    @GET
    @Path("/{id}")
    public E findOne(@PathParam("projectId") String projectId,
            @PathParam("id") String id) {
System.out.println("BaseCrudResource::findOne() - projectId: " + projectId);
System.out.println("BaseCrudResource::findOne() - entity id: " + id);
        //return getService().findOne(getUserSession(), projectId, id);

        E entity = getService().findOne(getUserSession(), projectId, id);

        return entity;
    }

    @POST
    @Path("/")
    public E create(@PathParam("projectId") String projectId,
            E entity) {
        //return getService().save(getUserSession(), projectId, entity);
        E new_entity = getService().save(getUserSession(), projectId, entity);
        return new_entity;
    }

    @PUT
    @Path("/")
    public E update(@PathParam("projectId") String projectId,
            E entity) {
        return getService().save(getUserSession(), projectId, entity);
    }


    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("projectId") String projectId,
            @PathParam("id") String id) {

System.out.println("BaseCrudResource:delete - projectId, launchId: " + projectId + ", " + id);
System.out.flush();

        boolean rc = getService().delete(getUserSession(), projectId, id);

System.out.println("BaseCrudResource:delete - after call 1 to getService.delete, rc: " + rc);
System.out.flush();

        if (rc == true) {
           return ok().build();
	} else {
	   return Response.serverError().entity("BaseCrudResource::delete 1 error").build();
	}
    }

    @GET
    @Path("/count")
    public long count(@PathParam("projectId") String projectId){
        return getService().count(getUserSession(), projectId, initFilter(request));
    }

    @DELETE
    @Path("/")
    public Response delete(@PathParam("projectId") String projectId) {
	    boolean rc = getService().delete(getUserSession(), projectId, initFilter(request));
System.out.println("BaseCrudResource:delete - after call 2 to getService.delete, rc: " + rc);
System.out.flush();
	    if (rc == true) {
	       return Response.ok().build();
	    } else {
	       return Response.serverError().entity("BaseCrudResource::delete 2 error").build();
	    }
    }

}
