package com.example.printfast.network;

import com.example.printfast.model.JobResponse;
import com.example.printfast.model.JobsResponse;
import com.example.printfast.model.LoginResponse;
import com.example.printfast.model.RegisterResponse;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.Query;
import retrofit2.http.Streaming;

public interface PrintFastApiService {

    @FormUrlEncoded
    @POST("auth_login.php")
    Call<LoginResponse> login(
            @Field("username") String username,
            @Field("password") String password
    );

    @FormUrlEncoded
    @POST("register_requester.php")
    Call<RegisterResponse> registerRequester(
            @Field("full_name") String fullName,
            @Field("username") String username,
            @Field("password") String password
    );

    @GET("list_jobs.php")
    Call<JobsResponse> listJobs(@Query("view") String view);

    @Multipart
    @POST("submit_job.php")
    Call<JobResponse> submitJob(
            @Part("document_title") RequestBody documentTitle,
            @Part("page_count") RequestBody pageCount,
            @Part("copies") RequestBody copies,
            @Part("print_mode") RequestBody printMode,
            @Part MultipartBody.Part pdfFile
    );

    @Multipart
    @POST("edit_job.php")
    Call<JobResponse> editJob(
            @Part("request_id") RequestBody requestId,
            @Part("document_title") RequestBody documentTitle,
            @Part("page_count") RequestBody pageCount,
            @Part("copies") RequestBody copies,
            @Part("print_mode") RequestBody printMode,
            @Part MultipartBody.Part pdfFile
    );

    @FormUrlEncoded
    @POST("cancel_job.php")
    Call<JobResponse> cancelJob(@Field("request_id") int requestId);

    @FormUrlEncoded
    @POST("update_status.php")
    Call<JobResponse> updateStatus(
            @Field("request_id") int requestId,
            @Field("status") String status
    );

    @Streaming
    @GET("download_pdf.php")
    Call<ResponseBody> downloadPdf(@Query("request_id") int requestId);
}
